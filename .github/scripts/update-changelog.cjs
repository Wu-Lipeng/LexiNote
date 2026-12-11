const fs = require('node:fs');
const { execFileSync } = require('node:child_process');

const [channel, tag] = process.argv.slice(2);
const android = channel === 'android';
const pattern = android ? /^android-v\d+\.\d+\.\d+(?:-beta\.\d+)?$/ : /^v\d+\.\d+\.\d+(?:-beta\.\d+)?$/;
if (!['android', 'plugin'].includes(channel) || !pattern.test(tag || '')) throw new Error('Invalid release channel or tag');
const git = (...args) => execFileSync('git', args, { encoding: 'utf8' }).trim();
const version = tag.replace(android ? /^android-v/ : /^v/, '');
const file = 'CHANGELOG.md';
let text = fs.readFileSync(file, 'utf8').replace(/\r\n/g, '\n');
const heading = android ? `### ${version} — ` : `## ${version} — `;
if (text.split('\n').some(line => line.startsWith(heading))) {
  console.log(`${channel} ${version} already has a changelog entry`);
  process.exit(0);
}

const match = android ? 'android-v*' : 'v*';
let previous = '';
try {
  if (version.includes('-')) previous = git('describe', '--tags', '--abbrev=0', `${tag}^`, '--match', match);
  else previous = git('tag', '--merged', `${tag}^`, '--list', match, '--sort=-version:refname').split('\n').find(t => (android ? /^android-v\d+\.\d+\.\d+$/ : /^v\d+\.\d+\.\d+$/).test(t)) || '';
} catch { /* Initial release has no previous tag. */ }
const paths = android ? ['android-app', '.github/workflows/android-release.yml'] : ['addon', 'build.ps1', 'package.json', '.github/workflows/release.yml'];
const range = previous ? `${previous}..${tag}` : tag;
const messages = git('log', '--no-merges', '--format=%B%x00', range, '--', ...paths).split('\0').map(message => message.trim()).filter(Boolean);
if (!messages.length) throw new Error(`No relevant commit messages found for ${tag}`);
const date = git('show', '-s', '--format=%cs', `${tag}^{commit}`);
const marker = android ? '## Android 版本\n' : '## Zotero 插件版本\n';
if (!text.includes(marker)) throw new Error(`Missing section: ${marker.trim()}`);
const entry = `\n${heading}${date}\n\n${messages.map(message => `- ${message.replace(/\r?\n/g, '\n  ')}`).join('\n')}\n`;
text = text.replace(marker, marker + entry);
fs.writeFileSync(file, text, 'utf8');
console.log(`Added ${channel} ${version} from ${messages.length} commit(s)`);
