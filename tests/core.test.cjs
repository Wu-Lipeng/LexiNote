const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const C = require('../addon/core.js');
const base = { ...C.defaults, endpoint: 'https://example.org/lookup?q={{word}}' };
test('Unicode single words; reject sentences and oversized selection', () => {
  assert.equal(C.defaults.autoHighlight, true);
  assert.equal(C.defaults.openNoteAfterSave, true);
  assert.equal(C.defaults.autoLocateSavedWord, true);
  assert.equal(C.defaults.noteLocateMode, 'select');
  assert.equal(C.defaults.showNoteLocateStatus, false);
  assert.equal(C.defaults.nutstoreAutoSync, false);
  assert.equal(C.defaults.nutstoreAutoSyncDebounce, 5);
  assert.equal(C.defaults.nutstoreAutoSyncMinInterval, 5);
  assert.equal(C.defaults.highlightColor, '#c0c0c0');
  for (const word of ['apple', 'café', 'naïve', "don't", 'well-being', '中文']) assert.equal(C.wordFrom(word), word);
  assert.equal(C.wordFrom('“apple,”'), 'apple');
  assert.equal(C.wordFrom('two words'), '');
  assert.equal(C.wordFrom('a'.repeat(81)), '');
  assert.equal(C.wordFrom('<script>'), '');
  assert.equal(C.normalize(undefined), '');
});
test('title-case English words include a lower-case lookup candidate', () => {
  assert.deepEqual(C.wordCandidates('Present'), ['Present', 'present']);
  assert.deepEqual(C.wordCandidates('present'), ['present']);
  assert.deepEqual(C.wordCandidates('USA'), ['USA']);
  assert.deepEqual(C.wordCandidates("Can't"), ["Can't", "can't"]);
  assert.deepEqual(C.wordCandidates("O'Reilly"), ["O'Reilly"]);
});
test('JSON substitution escapes quotes/newlines and preserves numeric types', () => {
  const c = C.validate({ ...base, method: 'POST', body: '{"q":"{{word}}","secret":"{{apiKey}}","n":2}' });
  const r = C.request(c, 'a"\\b', 'secret"\nvalue');
  assert.deepEqual(JSON.parse(r.body), {q:'a"\\b', secret:'secret"\nvalue', n:2});
  assert.ok(r.url.includes('a%22%5Cb'));
  assert.equal(r.headers['Content-Type'], 'application/json');
});
test('nested wildcard response arrays and absent optional fields', () => {
  const c = { ...base, meaningPath: '[*].meanings[*].definitions[*].definition', phoneticPath: '[0].phonetic' };
  const value = C.response([{phonetic:'/a/', meanings:[{definitions:[{definition:'一'},{definition:'二'}]},{definitions:[{definition:'一'}]}]}], c);
  assert.deepEqual(value, {meaning:'一\n二',phonetic:'/a/',example:''});
  assert.throws(() => C.response({},c), /没有找到释义/);
  assert.deepEqual(C.valuesAt('hello','$'), ['hello']);
});
test('reject dangerous/misconfigured endpoints and templates', () => {
  for(const endpoint of ['file:///tmp/{{word}}','http://remote.example/{{word}}','https://user:pass@example.org/{{word}}','https://{{word}}.example.org/','https://example.org/?key={{apiKey}}&q={{word}}']) {
    assert.throws(() => C.validate({...base, endpoint}));
  }
  assert.throws(() => C.validate({...base, headers:'{"x":"a\\nb"}'}));
  assert.throws(() => C.validate({...base, meaningPath:'__proto__.evil'}));
  assert.throws(() => C.validate({...base, headers:'{"x":"{{oops}}"}'}));
  assert.throws(() => C.validate({...base, endpoint:'https://example.org/'}));
  assert.doesNotThrow(() => C.validate({...base, endpoint:'http://127.0.0.1:18271/{{word}}'}));
});
test('required key validation', () => {
  const c = C.validate({...base,headers:'{"Authorization":"Bearer {{apiKey}}"}'});
  assert.throws(() => C.request(c,'hello',''),/密钥/);
  assert.equal(C.request(c,'hello','s').headers.Authorization, 'Bearer s');
});
test('Baidu general mode accepts own credentials or local trial mode', () => {
  assert.doesNotThrow(() => C.validate({ ...C.defaults, provider: 'baidu-general', baiduApiKey: 'key', baiduSecretKey: 'secret' }));
  assert.doesNotThrow(() => C.validate({ ...C.defaults, provider: 'baidu-general', useBaiduTrial: true }));
  assert.throws(() => C.validate({ ...C.defaults, provider: 'baidu-general' }), /百度 API Key/);
  assert.throws(() => C.validate({ ...C.defaults, openNoteAfterSave: 'yes' }), /保存后打开生词本/);
  assert.throws(() => C.validate({ ...C.defaults, autoLocateSavedWord: 'yes' }), /已保存单词定位/);
  assert.throws(() => C.validate({ ...C.defaults, showNoteLocateStatus: 'yes' }), /高亮定位提示/);
  assert.throws(() => C.validate({ ...C.defaults, nutstoreAutoSync: 'yes' }), /坚果云自动同步设置/);
  assert.throws(() => C.validate({ ...C.defaults, nutstoreAutoSyncDebounce: 0 }), /防抖延迟/);
  assert.equal(C.validate({ ...C.defaults, nutstoreAutoSyncMinInterval: 86400 }, true).nutstoreAutoSyncMinInterval, 86400);
  assert.throws(() => C.validate({ ...C.defaults, nutstoreAutoSyncMinInterval: 0 }), /最小间隔/);
  assert.throws(() => C.validate({ ...C.defaults, nutstoreAutoSyncMinInterval: Number.MAX_SAFE_INTEGER + 1 }), /最小间隔/);
});
function runtime(initialConfig = base, credentials = {}) {
  let sent = 0;
  const requests = [];
  const prefs = { 'extensions.lexinote.config': JSON.stringify(initialConfig) };
  class FakeXHR {
    open(method,url) { this.method=method; this.url=url; }
    setRequestHeader() {}
    send(body) { this.body=body; requests.push(this); sent++; }
    abort() { this.aborted = true; this.onabort?.(); }
    respond(status, value) { this.status=status; this.responseText=JSON.stringify(value); this.onload?.(); }
  }
  const context = vm.createContext({ LexiNoteCore:C, LexiNoteTrialCredentials:{baiduApiKey:'trial-key',baiduSecretKey:'trial-secret'}, XMLHttpRequest:FakeXHR, URL, setTimeout,clearTimeout,setInterval,clearInterval,
    Zotero:{Prefs:{get:key=>prefs[key] || '',set:(key,value)=>{prefs[key]=value;}},Libraries:{get:id=>id === 2 ? {libraryType:'group',groupID:99} : {libraryType:'user'}}}, Services:{logins:{findLogins:(_,__,name)=>credentials[name] ? [{password:credentials[name]}] : []}} });
  vm.runInContext(fs.readFileSync(require.resolve('../addon/runtime.js'),'utf8'),context);
  const app = vm.runInContext('new LexiNoteRuntime({id:"test",rootURI:""})',context);
  return {app,requests,prefs,context,sent:()=>sent};
}
test('local trial quota resets daily and stops after 50 requests', () => {
  const {app}=runtime(); app.trialDate=()=> '2026-09-16';
  for(let i=0;i<50;i++) app.consumeTrialQuota();
  assert.deepEqual({...app.trialStatus()},{configured:true,used:50,limit:50,remaining:0});
  assert.throws(()=>app.consumeTrialQuota(),/50\/50/);
  app.trialDate=()=> '2026-09-17';
  assert.deepEqual({...app.trialStatus()},{configured:true,used:0,limit:50,remaining:50});
});
test('provider credentials are stored separately and removed from configuration JSON', async () => {
  const {app,prefs}=runtime(); const stored={};
  app.setCredential=async(name,value)=>{stored[name]=value;};
  app.setKey=async value=>{stored['Generic API Key']=value;};
  await app.saveConfig({...C.defaults,provider:'baidu-general',baiduApiKey:'baidu-key',baiduSecretKey:'baidu-secret'},'ignored');
  assert.deepEqual(stored,{'Baidu General API Key':'baidu-key','Baidu General Secret Key':'baidu-secret'});
  assert.equal(app.config.baiduApiKey,'baidu-key'); assert.equal(app.config.baiduSecretKey,'baidu-secret');
  const persisted = JSON.parse(prefs['extensions.lexinote.config']);
  assert.equal(persisted.baiduApiKey,''); assert.equal(persisted.baiduSecretKey,'');
  await app.saveConfig({...C.defaults,provider:'baidu',baiduApiKey:'dictionary-key',baiduSecretKey:'dictionary-secret'},'ignored');
  assert.equal(stored['Baidu Dictionary API Key'],'dictionary-key');
  assert.equal(stored['Baidu Dictionary Secret Key'],'dictionary-secret');
  await app.saveConfig({...C.defaults,endpoint:'https://example.org/?q={{word}}'},'generic-key');
  assert.equal(stored['Generic API Key'],'generic-key');
});
test('saved Baidu credentials keep the dictionary provider configured', () => {
  const {app}=runtime();
  app.config={...C.defaults,provider:'baidu'};
  app.getCredential=name=>({
    'Baidu Dictionary API Key':'dictionary-key',
    'Baidu Dictionary Secret Key':'dictionary-secret'
  })[name] || '';
  assert.equal(app.isConfigured(),true);
});
test('startup restores saved Baidu credentials into the runtime configuration', () => {
  const {app,prefs}=runtime({...C.defaults,provider:'baidu'}, {
    'Baidu Dictionary API Key':'dictionary-key',
    'Baidu Dictionary Secret Key':'dictionary-secret'
  });
  assert.equal(app.config.baiduApiKey,'dictionary-key');
  assert.equal(app.config.baiduSecretKey,'dictionary-secret');
  const persisted = JSON.parse(prefs['extensions.lexinote.config']);
  assert.equal(persisted.baiduApiKey,''); assert.equal(persisted.baiduSecretKey,'');
});
test('saved-word matching accepts the query word, original selection, and legacy headings', () => {
  const {app}=runtime();
  assert.equal(app.matchesSavedWord({dataset:{lexinoteWord:'go',lexinoteOriginalWord:'went'},textContent:'go'}, 'go'), true);
  assert.equal(app.matchesSavedWord({dataset:{lexinoteWord:'go',lexinoteOriginalWord:'went'},textContent:'go'}, 'went'), true);
  assert.equal(app.matchesSavedWord({dataset:{},textContent:'Present'}, 'present'), true);
  assert.equal(app.matchesSavedWord({dataset:{lexinoteWord:'go',lexinoteOriginalWord:'went'},textContent:'go'}, 'gone'), false);
  assert.equal(app.annotationIDForHeading({dataset:{lexinoteAnnotationId:'annotation-1'}}), 'annotation-1');
  assert.equal(app.highlightMatchMethod('annotation-1', 'other', '', 'annotation-1', 'missing'), 'annotation');
  const duplicate = {dataset:{lexinoteWord:'present'},textContent:'Present'};
  const indexed = app.indexHeadings([duplicate, {dataset:{lexinoteWord:'present'},textContent:'present'}]);
  assert.equal(indexed.byWord.present.length, 2);
  assert.equal(app.isWordHeading({textContent:'Present',querySelector:()=>null}), true);
  assert.equal(app.isWordHeading({textContent:'Present',querySelector:()=>({})}), false);
  assert.equal(app.isWordHeading({textContent:'a linked heading',querySelector:()=>null}), false);
});
test('annotation association targets the saved entry when entries share one original selection', () => {
  const {app}=runtime();
  const first={dataset:{lexinoteWord:'first',lexinoteOriginalWord:'shared'},textContent:'first',querySelector:()=>null};
  const second={dataset:{lexinoteWord:'second',lexinoteOriginalWord:'shared'},textContent:'second',querySelector:()=>null};
  const root={querySelectorAll:()=>[first,second]};
  assert.equal(app.savedHeadingForAssociation(root, 'second', 'shared'), second);
  assert.equal(app.savedHeadingForAssociation(root, 'missing', 'shared'), null);
});
test('annotation association writes share the word-save queue', async () => {
  const {app}=runtime();
  const written=[];
  app.writeAnnotationID=async (_noteID, word)=>{written.push(word);};
  const first=app.saveAnnotationID(1, 'first', 'shared', 'annotation-1', 2);
  const second=app.saveAnnotationID(1, 'second', 'shared', 'annotation-2', 2);
  await Promise.all([first,second]);
  assert.deepEqual(written, ['first','second']);
});
test('auto-mark resolves an ID from reader annotations when Zotero returns no value', async () => {
  const {app}=runtime();
  const draft={position:{pageIndex:1,rects:[[10,20,30,40]]},sortIndex:1};
  const manager={_annotations:[],addAnnotation:async annotation=>{
    manager._annotations.push({id:'stored-annotation',type:annotation.type,position:annotation.position});
  }};
  app.readerInternal=()=>({_annotationManager:manager});
  app.readerFrame=()=>null;
  const result=await app.autoMark({}, draft);
  assert.deepEqual(JSON.parse(JSON.stringify(result)), {marked:true,annotationID:'stored-annotation'});
});
test('association writes flush the open note editor before changing its item', async () => {
  const {app,context}=runtime();
  const calls=[];
  const note={id:8,libraryID:1};
  context.Zotero.getMainWindow=()=>({ZoteroContextPane:{context:{_getNotesContext:()=>({_getCurrentEditor:()=>({item:note,saveSync:()=>calls.push('flush')})})}}});
  assert.equal(await app.flushOpenNoteEditor(note), true);
  assert.deepEqual(calls, ['flush']);
});
test('saved-word source links use the concise current page label', () => {
  const {app}=runtime();
  assert.equal(app.sourceLinkText({href:'zotero://open-pdf/library/items/ABC?page=3'}), '第 3 页');
  assert.equal(app.sourceLinkText({href:'zotero://open-pdf/library/items/ABC'}), '查看位置');
});
test('wordbook export filename uses a safe Zotero document title', () => {
  const {app}=runtime();
  assert.equal(app.wordbookFilename({getField:()=> 'A/B: C?'}), 'A B C-lexinote-wordbook.json');
  assert.equal(app.wordbookFilename({getField:()=> '   '}), '未命名文献-lexinote-wordbook.json');
});
test('Nutstore settings accept the official HTTPS DAV endpoint and per-document JSON filenames', () => {
  const {app}=runtime();
  const config = {...C.defaults, nutstoreEnabled:true};
  assert.deepEqual(JSON.parse(JSON.stringify(app.nutstoreConfig(config))), {
    serverUrl:'https://dav.jianguoyun.com/dav/', enabled:true
  });
  assert.equal(app.nutstoreFilename('my-wordbook.json'), 'my-wordbook.json');
  assert.equal(app.nutstoreFilename('my-wordbook'), 'my-wordbook.json');
  assert.equal(app.nutstoreFilename('my-wordbook.JSON'), 'my-wordbook.JSON');
  assert.equal(app.nutstoreFileUrl('my-wordbook.json'), 'https://dav.jianguoyun.com/dav/LexiNote/my-wordbook.json');
  assert.throws(() => app.nutstoreFilename(''), /不能为空/);
  assert.throws(() => app.nutstoreFilename('folder/wordbook.json'), /文件名/);
  assert.throws(() => app.nutstoreConfig({...config, nutstoreServerUrl:'http://dav.jianguoyun.com/dav/'}), /HTTPS/);
});
test('automatic Nutstore sync debounces per wordbook and preserves the configured minimum interval', async () => {
  const {app}=runtime({...base, nutstoreEnabled:true, nutstoreAutoSync:true, nutstoreAutoSyncDebounce:1, nutstoreAutoSyncMinInterval:2});
  app.isNutstoreConfigured=()=>true;
  app.savedNutstoreFilename=async()=> 'paper.json';
  const parent={id:42}; let queued=0;
  app.enqueueAutoSync=async id=>{queued++;assert.equal(id,42);};
  await app.scheduleAutoSync(parent); await app.scheduleAutoSync(parent);
  await new Promise(resolve=>setTimeout(resolve,1100));
  assert.equal(queued,1);
  app.autoSyncLastAt.set(42,Date.now());
  assert.ok(app.autoSyncDelayMilliseconds(42)>=1900);
  for (const timer of app.autoSyncTimers.values()) clearTimeout(timer);
});
test('long sync intervals wait in bounded timer segments without delaying the first sync', async () => {
  const {app,context}=runtime({...base, nutstoreEnabled:true, nutstoreAutoSync:true, nutstoreAutoSyncDebounce:1, nutstoreAutoSyncMinInterval:3000000});
  app.isNutstoreConfigured=()=>true; app.savedNutstoreFilename=async()=> 'paper.json';
  const timers=[]; context.setTimeout=(fn,delay)=>{timers.push({fn,delay});return timers.length;}; context.clearTimeout=()=>{};
  await app.scheduleAutoSync({id:42}); assert.equal(timers[0].delay,1000);
  app.autoSyncLastAt.set(42,Date.now()); await app.scheduleAutoSync({id:42});
  assert.equal(timers[1].delay,2147483647);
  timers[1].fn(); assert.equal(timers.length,3); assert.equal(timers[2].delay,2147483647);
});
test('automatic Nutstore sync restores a missing local filename mapping before queuing', async () => {
  const {app}=runtime({...base, nutstoreEnabled:true, nutstoreAutoSync:true, nutstoreAutoSyncDebounce:1, nutstoreAutoSyncMinInterval:1});
  app.isNutstoreConfigured=()=>true;
  app.savedNutstoreFilename=async()=> '';
  app.findNutstoreWordbookFilename=async()=> 'recovered.json';
  let saved=''; app.saveNutstoreFilename=async (_parent, filename)=>{saved=filename;};
  assert.equal(await app.scheduleAutoSync({id:43}),true);
  assert.equal(saved,'recovered.json');
  for (const timer of app.autoSyncTimers.values()) clearTimeout(timer);
});
test('automatic upload restores a mapping that is unavailable when its queue runs', async () => {
  const {app,context}=runtime({...base, nutstoreEnabled:true, nutstoreAutoSync:true, nutstoreAutoSyncDebounce:1, nutstoreAutoSyncMinInterval:1});
  const parent={id:44,deleted:false,isRegularItem:()=>true};
  context.Zotero.Items={getAsync:async()=>parent};
  app.isNutstoreConfigured=()=>true;
  app.savedNutstoreFilename=async()=> '';
  app.findNutstoreWordbookFilename=async()=> 'recovered.json';
  let saved='', uploaded='';
  app.saveNutstoreFilename=async (_parent, filename)=>{saved=filename;};
  app.syncWordbookToNutstore=async (_parent, filename)=>{uploaded=filename;return {entries:1,filename};};
  await app.enqueueAutoSync(44);
  assert.equal(saved,'recovered.json'); assert.equal(uploaded,'recovered.json');
});
test('plugin-originated automatic sync queues the changed wordbook without a global notifier', async () => {
  const {app}=runtime(); const queued=[];
  app.scheduleAutoSync=async parent=>queued.push(parent.id);
  app.queueAutoSync({id:12});
  await new Promise(resolve=>setImmediate(resolve));
  assert.deepEqual(queued,[12]);
});
test('automatic sync has an independent hard timeout for stalled WebDAV requests', async () => {
  const {app}=runtime();
  await assert.rejects(app.autoSyncWithTimeout(new Promise(()=>{}), 5), /超过 45 秒/);
});
test('wordbook identity uses a synced item key scoped to its Zotero library', () => {
  const {app}=runtime();
  assert.deepEqual(JSON.parse(JSON.stringify(app.wordbookIdentity({libraryID:1,key:'PARENT01'}))), {zoteroLibrary:'user',zoteroItemKey:'PARENT01'});
  assert.deepEqual(JSON.parse(JSON.stringify(app.wordbookIdentity({libraryID:2,key:'PARENT02'}))), {zoteroLibrary:'group:99',zoteroItemKey:'PARENT02'});
  assert.equal(app.wordbookMatchesParent({source:{zoteroLibrary:'user',zoteroItemKey:'PARENT01'}}, {libraryID:1,key:'PARENT01'}), true);
  assert.equal(app.wordbookMatchesParent({source:{zoteroLibrary:'group:99',zoteroItemKey:'PARENT01'}}, {libraryID:1,key:'PARENT01'}), false);
  assert.deepEqual(JSON.parse(JSON.stringify(app.nutstoreFilenamesFromResponse('<d:href>/dav/LexiNote/one%20book.json</d:href><href>/dav/LexiNote/two.json</href>'))), ['one book.json','two.json']);
  assert.equal(app.wordbookMatchesParent({entries:[{source:{zoteroItemKey:'PARENT01'}}]}, {libraryID:1,key:'PARENT01'}, true), true);
});
test('wordbook export recognizes standalone example labels and following lines', async () => {
  const {app}=runtime();
  const link = {href:'zotero://open-pdf/library/items/ATTACHMENT?page=2'};
  const definition = {tagName:'P',textContent:'n. 幅度',nextElementSibling:null,querySelector:()=>null};
  const exampleLabel = {tagName:'P',textContent:'例句',nextElementSibling:null,querySelector:()=>null};
  const exampleOne = {tagName:'P',textContent:'They measured the magnitude.',nextElementSibling:null,querySelector:()=>null};
  const exampleTwo = {tagName:'P',textContent:'The magnitude was large.',nextElementSibling:null,querySelector:()=>null};
  const source = {tagName:'P',textContent:'原文词：magnitude · 第 2 页 · 2026/9/16',nextElementSibling:null,querySelector:()=>link};
  definition.nextElementSibling=exampleLabel; exampleLabel.nextElementSibling=exampleOne; exampleOne.nextElementSibling=exampleTwo; exampleTwo.nextElementSibling=source;
  const heading={textContent:'magnitude',dataset:{lexinoteWord:'magnitude'},nextElementSibling:definition};
  const entry=await app.exportEntry(heading,{libraryID:1,key:'NOTE'}, {key:'PARENT',getField:()=> 'Paper'}, 0);
  assert.deepEqual(JSON.parse(JSON.stringify(entry.meanings)), ['n. 幅度']);
  assert.equal(entry.example, 'They measured the magnitude.\nThe magnitude was large.');
  assert.equal(Object.hasOwn(entry, 'sourceSentence'), false);
});
test('wordbook source sentence uses an unambiguous term on its indexed PDF page', () => {
  const {app}=runtime();
  const pages = 'Front matter\fThe magnitude of the result was significant. Another sentence.';
  assert.equal(app.sourceSentenceFromText(pages, 'magnitude', '2'), 'The magnitude of the result was significant.');
  assert.equal(app.sourceSentenceFromText('The word appears twice: word and word.', 'word', '1'), null);
  assert.equal(app.sourceSentenceFromText('No matching term here.', 'word', '1'), null);
});
test('wordbook source sentence anchors repeated words to the highlight rectangle', () => {
  const {app}=runtime();
  const items = [
    {str:'The',transform:[1,0,0,8,0,8],width:12,height:8},
    {str:'wavelet',transform:[1,0,0,8,20,8],width:24,height:8},
    {str:'is useful.',transform:[1,0,0,8,50,8],width:28,height:8},
    {str:'Another wavelet appears.',transform:[1,0,0,8,0,30],width:80,height:8}
  ];
  assert.equal(app.sourceSentenceFromPageItems(items, [[18, 2, 46, 18]], 'wavelet'), 'The wavelet is useful.');
});
test('current-format highlights only include configured single-word annotations', async () => {
  const {app}=runtime();
  const attachment={getAnnotations:()=>[
    {key:'one',annotationType:'highlight',annotationColor:'#c0c0c0',annotationText:'Present',annotationPosition:'{"pageIndex":2}'},
    {key:'two',annotationType:'underline',annotationColor:'#c0c0c0',annotationText:'skip',annotationPosition:'{"pageIndex":3}'},
    {key:'three',annotationType:'highlight',annotationColor:'#ff0000',annotationText:'skip',annotationPosition:'{"pageIndex":4}'},
    {key:'four',annotationType:'highlight',annotationColor:'#c0c0c0',annotationText:'two words',annotationPosition:'{"pageIndex":5}'}
  ]};
  assert.deepEqual(JSON.parse(JSON.stringify((await app.currentFormatHighlights(attachment)).map(({id,word,normalizedWord,pageIndex,pageLabel})=>({id,word,normalizedWord,pageIndex,pageLabel})))), [{id:'one',word:'Present',normalizedWord:'present',pageIndex:2,pageLabel:'3'}]);
});
test('current-format highlights are ordered by page, then top-to-bottom and left-to-right', async () => {
  const {app}=runtime();
  const attachment={getAnnotations:()=>[
    {key:'lower',annotationType:'highlight',annotationColor:'#c0c0c0',annotationText:'lower',annotationPosition:'{"pageIndex":0,"rects":[[30,20,40,10]]}'},
    {key:'right',annotationType:'highlight',annotationColor:'#c0c0c0',annotationText:'right',annotationPosition:'{"pageIndex":0,"rects":[[30,80,40,70]]}'},
    {key:'left',annotationType:'highlight',annotationColor:'#c0c0c0',annotationText:'left',annotationPosition:'{"pageIndex":0,"rects":[[10,80,20,70]]}'},
    {key:'next-page',annotationType:'highlight',annotationColor:'#c0c0c0',annotationText:'next',annotationPosition:'{"pageIndex":1,"rects":[[10,90,20,80]]}'}
  ]};
  assert.deepEqual(JSON.parse(JSON.stringify((await app.currentFormatHighlights(attachment)).map(item=>item.id))), ['left','right','lower','next-page']);
});
test('candidate lookup keeps successful spellings and reports no usable result', async () => {
  const {app}=runtime();
  app.lookup=async word=>{
    if (word === 'Present') return {meaning:'礼物',phonetic:'',example:''};
    if (word === 'present') return {meaning:'现在',phonetic:'',example:''};
    throw new Error('响应中没有找到释义，请检查释义字段路径或接口返回内容。');
  };
  assert.deepEqual(JSON.parse(JSON.stringify(await app.lookupCandidates('Present'))), [
    {word:'Present',result:{meaning:'礼物',phonetic:'',example:''}},
    {word:'present',result:{meaning:'现在',phonetic:'',example:''}}
  ]);
  app.lookup=async()=>{ throw new Error('百度词典没有返回结果。'); };
  await assert.rejects(app.lookupCandidates('Absent'), /未找到可用释义/);
});
test('cache hit; configuration changes invalidate; secrets not part of cache keys', async () => {
  const {app,requests,sent}=runtime();
  const first=app.lookup('hello'); requests[0].respond(200,{translation:'你好'});
  assert.equal((await first).meaning,'你好');
  await app.lookup('hello'); assert.equal(sent(),1);
  app.clearCache();
  const second=app.lookup('hello'); requests[1].respond(200,{translation:'新释义'});
  assert.equal((await second).meaning,'新释义');
  assert.deepEqual([...app.cache.keys()],['hello']);
});
test('cancellation settles promise and frees request slot', async () => {
  const {app,requests}=runtime(); const owner={};
  const pending=app.lookup('one',app.config,undefined,owner);
  owner.cancel();
  await assert.rejects(pending,/取消/);
  assert.equal(app.requests.size,0); assert.equal(requests[0].aborted,true);
  assert.equal(app.cache.size,0);
});
test('timeouts, non-JSON and rate limits produce readable errors', async () => {
  const {app,requests}=runtime();
  let pending=app.lookup('one'); requests[0].ontimeout(); await assert.rejects(pending,/超时/);
  pending=app.lookup('two'); requests[1].respond(429,{}); await assert.rejects(pending,/频繁/);
  pending=app.lookup('three'); requests[2].status=200; requests[2].responseText='<html>'; requests[2].onload();
  await assert.rejects(pending,/JSON/); assert.equal(app.requests.size,0);
});
test('bounded concurrency and response size', async () => {
  const {app,requests}=runtime();
  const all=['a','b','c'].map(w => app.lookup(w));
  await assert.rejects(app.lookup('d'),/其他单词/);
  requests[0].onprogress({loaded:1024*1024+1});
  await assert.rejects(all[0],/1 MB/);
  requests[1].respond(200,{translation:'B'}); requests[2].respond(200,{translation:'C'});
  await Promise.all(all.slice(1)); assert.equal(app.requests.size,0);
});
test('concurrent note saves are serialized and a failed save does not block later saves', async () => {
  const {app}=runtime(); const order=[]; let release;
  app.writeWord=async n=>{ order.push('start'+n); if(n===1) await new Promise(r=>release=r); if(n===2) throw new Error('fail'); order.push('end'+n); return n; };
  const p1=app.saveWord(1), p2=app.saveWord(2), p3=app.saveWord(3);
  const rejected=assert.rejects(p2,/fail/);
  await new Promise(r=>setImmediate(r)); assert.deepEqual(order,['start1']);
  release(); await Promise.all([p1,rejected,p3]);
  assert.deepEqual(order,['start1','end1','start2','start3','end3']);
});
test('LRU cache stays bounded and expired entries are fetched again', async () => {
  const {app,requests,sent}=runtime();
  for(let i=0;i<201;i++){const promise=app.lookup('word'+i);requests.at(-1).respond(200,{translation:'value'+i});await promise;}
  assert.equal(app.cache.size,200);assert.equal(app.cache.has('word0'),false);
  app.cache.get('word1').time=0;
  const promise=app.lookup('word1');requests.at(-1).respond(200,{translation:'refreshed'});
  assert.equal((await promise).meaning,'refreshed');assert.equal(sent(),202);
});
test('install manifest contains Zotero-required HTTPS update URL and bootstrap', () => {
  const manifest=JSON.parse(fs.readFileSync(require.resolve('../addon/manifest.json'),'utf8'));
  assert.equal(manifest.manifest_version,2);
  assert.equal(manifest.applications.zotero.id,'lexinote@local.tools');
  assert.equal(new URL(manifest.applications.zotero.update_url).protocol,'https:');
  assert.ok(manifest.applications.zotero.strict_max_version);
  assert.ok(fs.existsSync(require.resolve('../addon/bootstrap.js')));
});

test('reader sync button follows auto-sync visibility and per-document state', async () => {
  const {app,context}=runtime();
  context.Zotero.Items={getAsync:async id=>id===1?{parentID:42}:{id:42,isRegularItem:()=>true}};
  const button={style:{},isConnected:true,setAttribute(k,v){this[k]=v;},addEventListener(k,v){this[k]=v;}};
  app.renderSyncToolbar({reader:{itemID:1},doc:{createElementNS:()=>button,defaultView:{}},append:()=>{}});
  await new Promise(resolve=>setImmediate(resolve));
  assert.equal(button.hidden,true);
  app.config.nutstoreAutoSync=true; app.refreshSyncToolbar();
  assert.equal(button.hidden,false); assert.match(button.title,/尚未确认/); assert.match(button.innerHTML,/#8a9099/);
  app.setSyncState(42,'pending'); assert.match(button.title,/等待同步/); assert.match(button.innerHTML,/#d5962c/);
  app.setSyncState(42,'syncing'); assert.equal(button.disabled,true); assert.match(button.innerHTML,/<animateTransform/); assert.doesNotMatch(button.innerHTML,/#35a66a|#dc5555/);
  app.setSyncState(42,'found'); assert.match(button.innerHTML,/#35a66a/); assert.match(button.title,/已找到云端词库/);
  app.setSyncState(42,'synced'); assert.match(button.innerHTML,/#35a66a/);
  app.setSyncState(42,'error','网络异常'); assert.match(button.title,/网络异常/); assert.match(button.innerHTML,/#dc5555/);
  app.config.nutstoreAutoSync=false; app.refreshSyncToolbar(); assert.equal(button.hidden,true);
});

test('manual toolbar sync uses the clicked reader and serializes behind automatic upload', async () => {
  const {app}=runtime(); const parent={id:42}; let release; const events=[];
  app.toolbarParent=async()=>parent; app.isNutstoreConfigured=()=>true;
  app.savedNutstoreFilename=async()=> 'book.json';
  app.syncWordbookToNutstore=async(p,name)=>{events.push([p.id,name]);};
  app.autoSyncQueues.set(42,new Promise(resolve=>{release=resolve;}));
  const action=app.syncFromToolbar({itemID:1},{alert:()=>assert.fail('unexpected error')});
  await new Promise(resolve=>setImmediate(resolve)); assert.equal(events.length,0);
  release(); await action; assert.deepEqual(events,[[42,'book.json']]);
  assert.equal(app.syncStates.get(42).state,'synced');
});

test('reader toolbar restores DOM wrappers before constructing its HTML button', async () => {
  const {app,context}=runtime(); let restored=false, namespace='';
  const button={style:{},isConnected:true,setAttribute(){},addEventListener(){}};
  const doc={createElementNS(ns,name){namespace=ns;assert.equal(name,'button');return button;},defaultView:{}};
  context.Components={utils:{unwaiveXrays(value){assert.equal(value,'wrapped');restored=true;return doc;}}};
  app.toolbarParent=async()=>({id:1});
  app.renderSyncToolbar({reader:{itemID:2},doc:'wrapped',append:()=>{}});
  await new Promise(resolve=>setImmediate(resolve));
  assert.equal(restored,true);assert.equal(namespace,'http://www.w3.org/1999/xhtml');
});

test('opening a reader finds an existing cloud wordbook and queues sync once', async () => {
  const {app}=runtime({...base,nutstoreAutoSync:true}); const parent={id:42}; const reader={}; let scans=0,scheduled=0,saved='';
  app.isNutstoreConfigured=()=>true; app.findNutstoreWordbookFilename=async()=>{scans++;return 'paper.json';};
  app.savedNutstoreFilename=async()=>''; app.saveNutstoreFilename=async(_p,n)=>{saved=n;};
  app.scheduleAutoSync=async(_p,options)=>{scheduled++;assert.equal(options.keepFoundState,true);return true;};
  app.syncOnReaderOpen(reader,parent); await app.openSyncChecks.get(42); app.syncOnReaderOpen(reader,parent);
  assert.equal(scans,1);assert.equal(saved,'paper.json');assert.equal(scheduled,1);assert.equal(app.syncStates.get(42).state,'found');
});

test('reader open does not create or sync a missing cloud file and reports lookup errors', async () => {
  const {app}=runtime({...base,nutstoreAutoSync:true});app.isNutstoreConfigured=()=>true;app.savedNutstoreFilename=async()=>'';let scheduled=0;
  app.findNutstoreWordbookFilename=async()=>'';app.scheduleAutoSync=async()=>{scheduled++;};
  app.syncOnReaderOpen({}, {id:10});await app.openSyncChecks.get(10);
  assert.equal(app.syncStates.get(10).state,'unknown');assert.equal(scheduled,0);
  app.findNutstoreWordbookFilename=async()=>{throw Error('网络失败');};
  app.syncOnReaderOpen({}, {id:11});await app.openSyncChecks.get(11);
  assert.equal(app.syncStates.get(11).state,'error');assert.match(app.syncStates.get(11).message,/网络失败/);
});


test('opening mapped wordbook checks only the saved cloud file', async () => {
  const {app,context}=runtime(); const parent={id:9,libraryID:1,key:'PARENT'};let gets=0,scans=0;
  app.nutstoreAuthorization=()=> 'test'; app.findNutstoreWordbookFilename=async()=>{scans++;return 'fallback.json';};
  context.Zotero.HTTP={request:async(method)=>{assert.equal(method,'GET');gets++;return {responseText:JSON.stringify({format:'lexinote-wordbook',source:{zoteroLibrary:'user',zoteroItemKey:'PARENT'}})};}};
  assert.equal(await app.findNutstoreWordbookForOpen(parent,'book.json'),'book.json');assert.equal(gets,1);assert.equal(scans,0);
  context.Zotero.HTTP.request=async()=>{let error=Error('missing');error.status=404;throw error;};
  assert.equal(await app.findNutstoreWordbookForOpen(parent,'book.json'),'fallback.json');assert.equal(scans,1);
  context.Zotero.HTTP.request=async()=>{throw Error('network error');};
  await assert.rejects(app.findNutstoreWordbookForOpen(parent,'book.json'),/network error/);assert.equal(scans,1);
});

test('reader toolbar paints before attachment and updates all readers independently', async () => {
  const {app,context}=runtime({...base,nutstoreAutoSync:true});
  context.Zotero.Items={getAsync:async id=>id===1?{parentID:101}:id===2?{parentID:102}:{id,isRegularItem:()=>true}};
  app.isNutstoreConfigured=()=>false;
  const make=()=>({style:{},isConnected:false,setAttribute(k,v){this[k]=v;},addEventListener(){}});
  const first=make(),second=make();
  app.renderSyncToolbar({reader:{itemID:1},doc:{createElementNS:()=>first,defaultView:{}},append:()=>{}});
  app.renderSyncToolbar({reader:{itemID:2},doc:{createElementNS:()=>second,defaultView:{}},append:()=>{}});
  await new Promise(resolve=>setImmediate(resolve));
  assert.match(first.innerHTML,/#8a9099/);assert.match(second.innerHTML,/#8a9099/);
  first.isConnected=true;second.isConnected=true;
  app.setSyncState(101,'synced');app.setSyncState(102,'error','网络错误');
  assert.match(first.innerHTML,/#35a66a/);assert.match(second.innerHTML,/#dc5555/);
  first.isConnected=false;app.setSyncState(102,'synced');
  assert.match(second.innerHTML,/#35a66a/);assert.equal(app.syncToolbarButtons.size,1);
});

test('a broken reader DOM cannot prevent other toolbar buttons from updating', () => {
  const {app}=runtime({...base,nutstoreAutoSync:true});
  const bad={get isConnected(){throw Error('closed window');}};
  const good={isConnected:true,style:{},setAttribute(){}};
  app.syncToolbarButtons.add({button:bad,parentID:1});app.syncToolbarButtons.add({button:good,parentID:2});
  app.setSyncState(2,'synced');assert.match(good.innerHTML,/#35a66a/);assert.equal(app.syncToolbarButtons.size,1);
});

test('missing local filename stays gray while cloud lookup runs', async () => {
  const {app}=runtime({...base,nutstoreAutoSync:true}); app.isNutstoreConfigured=()=>true;
  let finishLookup;app.savedNutstoreFilename=async()=>'';
  app.findNutstoreWordbookForOpen=()=>new Promise(resolve=>{finishLookup=resolve;});
  app.saveNutstoreFilename=async()=>{};app.scheduleAutoSync=async()=>true;
  app.syncOnReaderOpen({}, {id:55});await new Promise(resolve=>setImmediate(resolve));
  assert.equal(app.syncStates.get(55).state,'unknown');assert.match(app.syncStates.get(55).message,/正在云端查找/);
  finishLookup('paper.json');await app.openSyncChecks.get(55);assert.equal(app.syncStates.get(55).state,'found');
});
