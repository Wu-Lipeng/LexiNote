// Browser DOM tests with a simulated Zotero data layer, not desktop compatibility certification.
const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const path=require('node:path');
const {chromium}=require('playwright');
test('DOM note integrity, popup interaction and settings round trip',async()=>{
  const browser=await chromium.launch({channel:'msedge',headless:true});
  try {
    const page=await browser.newPage();
    await page.setContent('<html><body></body></html>');
    await page.addScriptTag({path:path.resolve(__dirname,'../addon/core.js')});
    await page.addScriptTag({path:path.resolve(__dirname,'../addon/runtime.js')});
    const results=await page.evaluate(async()=>{
      const results=[];const check=(v,msg)=>{if(!v)throw Error(msg);results.push(msg);};
      const store=new Map();let nextID=1;
      class Item {
        constructor(type){this.type=type;this.libraryID=1;this.tags=[];this.text='';this.deleted=false;this.key='KEY'+nextID;}
        isAttachment(){return this.type==='attachment';} isRegularItem(){return this.type==='journalArticle';} isNote(){return this.type==='note';}
        isEditable(){return !this.readOnly;} hasTag(tag){return this.tags.includes(tag);} addTag(tag){this.tags.push(tag);}
        getNote(){return this.text;} setNote(text){this.text=text;}
        getNotes(){return [...store.values()].filter(n=>n.type==='note'&&n.parentID===this.id&&!n.deleted).map(n=>n.id);}
        async saveTx(){await new Promise(r=>setTimeout(r,1));if(this.type==='note'){const doc=new DOMParser().parseFromString(this.text,'text/html');for(const h of doc.querySelectorAll('h3')) for(const attr of [...h.attributes]) if(attr.name.startsWith('data-lexinote-')) h.removeAttribute(attr.name);this.text=doc.body.innerHTML;}if(!this.id)this.id=nextID++;store.set(this.id,this);return this.id;}
        async reload(){this.reloaded=true;return this;}
      }
      let pref='{}';
      const openedNotes=[];const scrollBox={scrollHeight:321,scrollTop:0};let locatedHeading=false;
      const savedHeading={dataset:{lexinoteWord:'alpha'},textContent:'alpha',scrollIntoView:options=>{locatedHeading=options.block==='center';}};
      const sideDocument={querySelector:s=>s==='.editor-core'?scrollBox:null,querySelectorAll:s=>s==='h3'?[savedHeading]:[],addEventListener:()=>{},removeEventListener:()=>{}};
      const sideEditor={focus:async()=>{},getCurrentInstance:()=>({_iframeWindow:{document:sideDocument}})};
      const notesContext={_setPinnedNote:note=>openedNotes.push(note.id),_getCurrentEditor:()=>sideEditor};
      const context={mode:'item',_getNotesContext:()=>notesContext};const contextPane={collapsed:true,context};
      window.Zotero={Prefs:{get:()=>pref,set:(k,v)=>pref=v},Item,Items:{getAsync:async id=>Array.isArray(id)?id.map(x=>store.get(x)):store.get(id)},Libraries:{get:()=>({libraryType:'user'})},getMainWindow:()=>({ZoteroContextPane:contextPane}),Reader:{unregisterEventListener(){}}};
      window.Services={prompt:{BUTTON_POS_0:1,BUTTON_POS_1:256,BUTTON_TITLE_IS_STRING:127,confirmEx:()=>1},logins:{findLogins:()=>[],removeLogin:()=>{}}};
      const app=new LexiNoteRuntime({id:'test',rootURI:''});window.Zotero.LexiNote=app;
      app.getKey=()=>'';app.setKey=async()=>{};
      const onlyReadin=new Item('journalArticle');await onlyReadin.saveTx();
      const onlyNote=new Item('note');onlyNote.parentID=onlyReadin.id;onlyNote.setNote('<h1>ReadIN 词汇</h1>');await onlyNote.saveTx();
      await Promise.all([app.saveNutstoreFilename(onlyReadin,'paper.json'),app.saveNutstoreFilename(onlyReadin,'paper.json')]);
      const created=onlyReadin.getNotes().map(id=>store.get(id)).filter(n=>n.hasTag(app.tag));
      check(created.length===1,'Concurrent sync creates one LexiNote notebook');
      check(!created[0].getNote().includes('<h3') && await app.savedNutstoreFilename(onlyReadin)==='paper.json','Empty notebook retains sync filename');
      const readonly=new Item('journalArticle');readonly.readOnly=true;await readonly.saveTx();
      let readonlyRejected=false;try { await app.saveNutstoreFilename(readonly,'paper.json'); } catch(e) { readonlyRejected=e.message.includes('只读'); }
      check(readonlyRejected && readonly.getNotes().length===0,'Read-only library does not create a notebook');
      const p=new Item('journalArticle');await p.saveTx();
      const a=new Item('attachment');a.parentID=p.id;await a.saveTx();
      const a2=new Item('attachment');a2.parentID=p.id;await a2.saveTx();
      const entry=(word,id=a.id)=>({attachmentID:id,word,result:{meaning:'释义 '+word,phonetic:'/test/',example:'An example.'},pageLabel:'3',pageIndex:2});
      const saved=await Promise.all([app.saveWord(entry('alpha')),app.saveWord(entry('beta',a2.id)),app.saveWord(entry('alpha'))]);
      check(saved.every(x=>x.noteID===saved[0].noteID)&&p.getNotes().length===1,'Concurrent saves and multiple attachments use one note');
      check(saved[2].duplicate,'Duplicate word detected');
      const note=store.get(saved[0].noteID);
      check(note.getNote().includes('alpha')&&note.getNote().includes('beta'),'Concurrent words preserved');
      const sharedHighlightWord=entry('manual-query');sharedHighlightWord.originalWord='originword';
      const savedSharedHighlightWord=await app.saveWord(sharedHighlightWord);
      check(!savedSharedHighlightWord.duplicate&&note.getNote().includes('manual-query'),'Different words from one highlight are saved separately');
      check((await app.saveWord(sharedHighlightWord)).duplicate,'Same word remains a duplicate even when it shares a highlight');
      const legacyDoc=new DOMParser().parseFromString(note.getNote(),'text/html');
      const legacyHeading=[...legacyDoc.querySelectorAll('h3')].find(h=>h.textContent==='manual-query');
      delete legacyHeading.dataset.lexinoteOriginalWord;
      check(app.matchesSavedWord(legacyHeading,'originword'),'Original source word matches even when the heading attribute is missing');
      check(!app.matchesSavedWord(legacyHeading,'unrelated'),'Original source fallback does not match another word');
      check(app.indexHeadings([legacyHeading]).byWord.originword?.[0]===legacyHeading,'Highlight matching indexes the persisted original word without custom attributes');
      note.setNote(legacyDoc.body.innerHTML);
      check((await app.findSavedWord(a.id,'originword'))?.noteID===note.id,'Original selection locates a saved manual lookup without its heading attribute');
      let manualLocated=false;legacyHeading.scrollIntoView=()=>{manualLocated=true;};
      const oldQueryAll=sideDocument.querySelectorAll;sideDocument.querySelectorAll=s=>s==='h3'?[legacyHeading]:[];
      check(await app.revealSavedWord(a.id,'originword') && manualLocated,'Original selection scrolls to the manually queried entry');
      sideDocument.querySelectorAll=oldQueryAll;
      const directAssociation=await app.saveWord({...entry('associated'),annotationID:'annotation-direct'});
      check(!directAssociation.duplicate&&note.getNote().includes('annotation=annotation-direct'),'New entries persist their annotation ID in the initial note write');
      let lostOriginal=false;try{await app.verifySavedWord(note.id,'associated','different');}catch(e){lostOriginal=e.message.includes('原文词信息未能保存');}
      check(lostOriginal,'Verification reports a missing original word after save');
      let lostAnnotation=false;try{await app.verifySavedWord(note.id,'associated','associated','missing');}catch(e){lostAnnotation=e.message.includes('高亮关联未能保存');}
      check(lostAnnotation,'Verification reports a missing annotation association after save');
      check(note.reloaded,'Saved note is reloaded and verified before it is reported as saved');
      check(note.getNote().includes('?page=3'),'Source page link preserved');
      note.setNote(note.getNote().replace('</h1>','</h1><p>Manual text</p>'));
      const evil=entry('gamma');evil.result.meaning='<script>alert(1)</script>';
      await app.saveWord(evil);
      check(note.getNote().includes('Manual text'),'User edits preserved');
      check(note.getNote().includes('&lt;script&gt;')&&!note.getNote().includes('<script>'),'API text cannot inject HTML');
      const parent2=new Item('journalArticle');await parent2.saveTx();const att2=new Item('attachment');att2.parentID=parent2.id;await att2.saveTx();
      const other=await app.saveWord(entry('alpha',att2.id));check(other.noteID!==note.id,'Different documents have separate notes');
      p.readOnly=true;let rejected=false;try{await app.saveWord(entry('no'));}catch(e){rejected=e.message.includes('只读');}check(rejected,'Read-only library rejected');p.readOnly=false;
      const orphan=new Item('attachment');await orphan.saveTx();rejected=false;try{await app.saveWord(entry('no',orphan.id));}catch(e){rejected=e.message.includes('父条目');}check(rejected,'Standalone attachment explained');
      app.config={...LexiNoteCore.defaults,endpoint:'https://example.org/?q={{word}}',delay:150};
      const readinNote=new Item('note');readinNote.parentID=p.id;
      readinNote.setNote('<h1>ReadIN 词汇</h1><p>ReadIN · 2 个词</p><p><b>Alpha</b> /alpha/</p><p>这里：<b>语境释义</b><br>词典：词典释义</p><p>原文：An <b>alpha</b> example.<br><a href="zotero://open-pdf/library/items/TEST?page=1">第 3 页</a> · 2026/12/21 · #标签</p><hr><p><b>deviation</b> /test/</p><p>这里：<b>偏离</b><br>词典：偏差</p><p>原文：Some <b>deviations</b> occur.<br><a href="zotero://open-pdf/library/items/TEST?page=2">第 4 页</a> · 2026/12/22</p>');await readinNote.saveTx();
      let exported=await app.exportWordbook(p);const alpha=exported.entries.find(e=>e.word==='alpha');const deviation=exported.entries.find(e=>e.word==='deviation');
      check(alpha.meanings.includes('释义 alpha')&&exported.entries.filter(e=>e.normalizedWord==='alpha').length===1,'LexiNote duplicate wins by default');
      check(deviation.originalWord==='deviations'&&deviation.sourceSentence==='Some deviations occur.'&&deviation.source.pageLabel==='4','ReadIN source and original form exported');
      const readinID=deviation.id;app.config.wordbookDuplicatePreference='readin';exported=await app.exportWordbook(p);
      check(exported.entries.find(e=>e.normalizedWord==='alpha').id===alpha.id&&exported.entries.find(e=>e.normalizedWord==='alpha').meanings.join('\n')==='词典释义','ReadIN duplicate retains LexiNote ID and strips the dictionary label');
      check(exported.entries.find(e=>e.word==='deviation').id===readinID,'ReadIN ID remains stable across exports');
      readinNote.setNote(readinNote.getNote().replace('<br>词典：偏差',''));exported=await app.exportWordbook(p);
      check(exported.entries.find(e=>e.word==='deviation').meanings.length===0,'ReadIN without dictionary meaning does not export contextual meaning');
      const configured=app.isNutstoreConfigured;const queue=app.queueAutoSync;const notified=[];
      app.isNutstoreConfigured=()=>true;app.queueAutoSync=parent=>notified.push(parent.id);app.config.nutstoreAutoSync=true;
      await app.onReadinNotesChanged('modify','item',[readinNote.id,note.id]);
      check(notified.length===1&&notified[0]===p.id,'ReadIN changes enqueue only their parent document');
      await app.onReadinNotesChanged('delete','item',[readinNote.id]);app.config.nutstoreAutoSync=false;await app.onReadinNotesChanged('modify','item',[readinNote.id]);
      check(notified.length===1,'Delete notifications and disabled auto sync do not enqueue');app.queueAutoSync=queue;app.isNutstoreConfigured=configured;
      readinNote.setNote(readinNote.getNote().replace('2 个词','3 个词'));let badReadin=false;try{await app.exportWordbook(p);}catch(e){badReadin=e.message.includes('数量');}check(badReadin,'Malformed ReadIN count blocks export');
      readinNote.deleted=true;
      const openedBeforeDisable=openedNotes.length;app.config.openNoteAfterSave=false;
      check(await app.openNotebookAtEnd(999)===false&&openedNotes.length===openedBeforeDisable,'Disabled notebook opening does not open a note');
      app.config.openNoteAfterSave=true;
      check(await app.revealSavedWord(a.id,'alpha')===true&&openedNotes.at(-1)===note.id&&locatedHeading,'Existing word opens its notebook at the matching heading');
      const openedBeforeLocateDisable=openedNotes.length;app.config.autoLocateSavedWord=false;
      check(await app.revealSavedWord(a.id,'alpha')===false&&openedNotes.length===openedBeforeLocateDisable,'Disabled saved-word location does not open a note');
      app.config.autoLocateSavedWord=true;
      app.config.enabled=false;app.config.openNoteAfterSave=false;const openedBeforeDisabledQuery=openedNotes.length;
      app.selection({reader:{itemID:a.id},doc:document,params:{annotation:{text:'alpha'}},append:node=>document.body.append(node)});
      await new Promise(r=>setTimeout(r,10));
      check(openedNotes.length===openedBeforeDisabledQuery+1&&!document.querySelector('.lexinote-popup'),'Saved-word location remains available when query and save-location are disabled');
      app.config.enabled=true;app.config.openNoteAfterSave=true;
      app.lookup=async word=>({meaning:'释义 '+word,phonetic:'/test/',example:'Example.'});
      const reader={itemID:a.id};let popup;
      const event=word=>({reader,doc:document,params:{annotation:{text:word,pageLabel:'4',position:{pageIndex:3}}},append:node=>{popup=node;document.body.append(node);}});
      app.selection(event('delta'));
      popup=document.querySelector('.lexinote-popup');
      await new Promise(r=>setTimeout(r,180));
      check(popup.textContent.includes('释义 delta'),'Popup displays lookup result');
      const queryInput=popup.querySelector('input[aria-label="查询单词"]');
      check(queryInput.value==='delta','Popup query input starts with selected word');
      queryInput.value='gamma';[...popup.querySelectorAll('button')].find(b=>b.textContent==='查询').click();
      await new Promise(r=>setTimeout(r,10));
      check(popup.textContent.includes('释义 delta')&&popup.textContent.includes('释义 gamma')&&queryInput.value==='gamma','Manual query appends a result and updates the input');
      [...popup.querySelectorAll('button')].find(b=>b.textContent==='保存 delta').click();await app.noteQueue;await new Promise(r=>setTimeout(r,10));
      check(note.getNote().includes('delta')&&popup.textContent.includes('已追加'),'Popup save writes to originating note');
      check(openedNotes.at(-1)===note.id&&contextPane.collapsed===false&&context.mode==='notes'&&scrollBox.scrollTop===scrollBox.scrollHeight,'New word opens its notebook at the side-panel bottom');
      const old=popup;app.selection(event('epsilon'));popup=document.querySelector('.lexinote-popup');check(!old.isConnected,'New selection removes old popup');
      await new Promise(r=>setTimeout(r,180));popup.remove();await new Promise(r=>setTimeout(r,10));check(app.popups.size===0,'Disconnected popup cleans up');
      note.deleted=true;const replacement=await app.saveWord(entry('zeta'));check(replacement.noteID!==note.id,'Trashed note is not reused');
      app.stop();
      return results;
    });
    assert.equal(results.length,43);
    const markup=fs.readFileSync(path.resolve(__dirname,'../addon/preferences.xhtml'),'utf8');
    await page.evaluate(markup=>{
      const parsed=new DOMParser().parseFromString(markup,'application/xml');
      if(parsed.querySelector('parsererror'))throw Error(parsed.querySelector('parsererror').textContent);
      document.body.append(document.importNode(parsed.documentElement,true));
    },markup);
    await page.addScriptTag({path:path.resolve(__dirname,'../addon/preferences.js')});
    await page.evaluate(()=>LexiNotePreferences.init());
    assert.deepEqual(await page.evaluate(()=>({
      headings:[...document.querySelectorAll('#lexinote-feature-settings h3')].map(heading=>heading.textContent),
      controls:[...document.querySelectorAll('#lexinote-feature-settings input, #lexinote-feature-settings select, #lexinote-feature-settings button')].map(control=>control.id)
    })),{
      headings:['划词查询','划词标记','定位','操作'],
      controls:['lexinote-enabled','lexinote-delay','lexinote-timeout','lexinote-autoHighlight','lexinote-highlightColor','lexinote-highlightType','lexinote-autoLocateSavedWord','lexinote-openNoteAfterSave','lexinote-noteLocateMode','lexinote-showNoteLocateStatus','lexinote-restoreFeatures','lexinote-syncHighlights','lexinote-sortWordbook','lexinote-diagnoseSourceSentences']
    });
    assert.equal(await page.evaluate(()=>{const $=id=>document.getElementById('lexinote-'+id);$('autoHighlight').checked=false;$('autoHighlight').dispatchEvent(new Event('change'));return $('autoHighlightOptions').hidden;}),true);
    assert.equal(await page.evaluate(()=>{const $=id=>document.getElementById('lexinote-'+id);$('autoHighlight').checked=true;$('autoHighlight').dispatchEvent(new Event('change'));return $('autoHighlightOptions').hidden;}),false);
    assert.deepEqual(await page.evaluate(()=>{const $=id=>document.getElementById('lexinote-'+id);$('enabled').checked=false;$('enabled').dispatchEvent(new Event('change'));return {query:$('queryOptions').hidden,highlighting:$('highlightingModule').hidden,openNote:$('openNoteAfterSaveOption').hidden,locate:$('autoLocateSavedWord').closest('p').hidden};}),{query:true,highlighting:true,openNote:true,locate:false});
    assert.deepEqual(await page.evaluate(()=>{const $=id=>document.getElementById('lexinote-'+id);$('enabled').checked=true;$('enabled').dispatchEvent(new Event('change'));return {query:$('queryOptions').hidden,highlighting:$('highlightingModule').hidden,openNote:$('openNoteAfterSaveOption').hidden};}),{query:false,highlighting:false,openNote:false});
    assert.deepEqual(await page.evaluate(()=>{
      const $=id=>document.getElementById('lexinote-'+id);
      return {debounce:$('nutstoreAutoSyncDebouncePreset').value,minInterval:$('nutstoreAutoSyncMinIntervalPreset').value,debounceCustom:$('nutstoreAutoSyncDebounce').style.display,minIntervalCustom:$('nutstoreAutoSyncMinInterval').style.display};
    }),{debounce:'5',minInterval:'5',debounceCustom:'none',minIntervalCustom:'none'});
    const restored=await page.evaluate(()=>{
      const $=id=>document.getElementById('lexinote-'+id);
      let confirmation='';window.confirm=message=>{confirmation=message;return true;};
      $('enabled').checked=false;$('autoHighlight').checked=true;$('openNoteAfterSave').checked=false;$('autoLocateSavedWord').checked=false;$('highlightColor').value='#123456';$('highlightType').value='underline';$('delay').value='900';$('timeout').value='2000';
      $('restoreFeatures').click();
      return {
        featureHeading:$('feature-settings').querySelector('h2').textContent,
        interfaceHeading:$('interface-settings').querySelector('h2').textContent,
        enabled:$('enabled').checked,autoHighlight:$('autoHighlight').checked,openNoteAfterSave:$('openNoteAfterSave').checked,autoLocateSavedWord:$('autoLocateSavedWord').checked,color:$('highlightColor').value,type:$('highlightType').value,delay:$('delay').value,timeout:$('timeout').value,
        status:$('status').textContent,confirmation
      };
    });
    assert.deepEqual(restored,{featureHeading:'功能设置',interfaceHeading:'接口设置',enabled:true,autoHighlight:true,openNoteAfterSave:true,autoLocateSavedWord:true,color:'#c0c0c0',type:'highlight',delay:'350',timeout:'12000',status:'已恢复功能默认设置。请点击“保存设置”以应用。',confirmation:'确定恢复功能默认设置吗？接口设置和已保存凭据不会改变。'});
    const saveOnClose=await page.evaluate(async()=>{
      let closeCalls=0;window.close=()=>closeCalls++;
      let promptArgs;Services.prompt.confirmEx=(...args)=>{promptArgs=args;return 0;};
      const event=new Event('close',{cancelable:true});window.dispatchEvent(event);
      await new Promise(resolve=>setTimeout(resolve,0));
      return {prevented:event.defaultPrevented,title:promptArgs[1],message:promptArgs[2],save:promptArgs[4],discard:promptArgs[5],closeCalls};
    });
    assert.deepEqual(saveOnClose,{prevented:true,title:'未保存的设置',message:'设置尚未保存。请选择保存或不保存后关闭设置窗口。',save:'保存',discard:'不保存',closeCalls:1});
    const discardOnClose=await page.evaluate(()=>{
      const $=id=>document.getElementById('lexinote-'+id);$('delay').value='600';$('delay').dispatchEvent(new Event('input',{bubbles:true}));
      let closeCalls=0;window.close=()=>closeCalls++;Services.prompt.confirmEx=()=>1;
      const event=new Event('close',{cancelable:true});window.dispatchEvent(event);return {prevented:event.defaultPrevented,closeCalls};
    });
    assert.deepEqual(discardOnClose,{prevented:true,closeCalls:1});
    const firstSaveStatus=await page.evaluate(async()=>{
      document.getElementById('lexinote-delay').value='300';document.getElementById('lexinote-save').click();
      await new Promise(resolve=>setTimeout(resolve,0));
      return document.getElementById('lexinote-status').textContent;
    });
    assert.equal(firstSaveStatus,'设置已保存，立即生效。');
    assert.equal(await page.evaluate(()=>Zotero.LexiNote.config.delay),300);
    const presetCloseWarning=await page.evaluate(()=>{
      const $=id=>document.getElementById('lexinote-'+id);
      $('nutstoreAutoSyncDebouncePreset').value='custom';$('nutstoreAutoSyncDebouncePreset').dispatchEvent(new Event('change'));
      $('nutstoreAutoSyncDebouncePreset').value='60';$('nutstoreAutoSyncDebouncePreset').dispatchEvent(new Event('change'));
      let promptArgs;let closeCalls=0;window.close=()=>closeCalls++;Services.prompt.confirmEx=(...args)=>{promptArgs=args;return 1;};
      const event=new Event('close',{cancelable:true});window.dispatchEvent(event);
      return {prevented:event.defaultPrevented,title:promptArgs[1],message:promptArgs[2],closeCalls};
    });
    assert.deepEqual(presetCloseWarning,{prevented:true,title:'未保存的设置',message:'设置尚未保存。请选择保存或不保存后关闭设置窗口。',closeCalls:1});
    const syncIntervals=await page.evaluate(async()=>{
      const $=id=>document.getElementById('lexinote-'+id);
      $('nutstoreAutoSyncDebouncePreset').value='custom';$('nutstoreAutoSyncDebouncePreset').dispatchEvent(new Event('change'));
      $('nutstoreAutoSyncDebounce').value='42';
      $('nutstoreAutoSyncMinIntervalPreset').value='86400';$('nutstoreAutoSyncMinIntervalPreset').dispatchEvent(new Event('change'));
      $('wordbookDuplicatePreference').value='readin';$('wordbookDuplicatePreference').dispatchEvent(new Event('change'));
      $('save').click();
      await new Promise(resolve=>setTimeout(resolve,0));
      return {debounce:Zotero.LexiNote.config.nutstoreAutoSyncDebounce,minInterval:Zotero.LexiNote.config.nutstoreAutoSyncMinInterval,debounceVisible:$('nutstoreAutoSyncDebounce').style.display,minIntervalVisible:$('nutstoreAutoSyncMinInterval').style.display};
    });
    assert.deepEqual(syncIntervals,{debounce:42,minInterval:86400,debounceVisible:'block',minIntervalVisible:'none'});
    assert.equal(await page.evaluate(()=>Zotero.LexiNote.config.wordbookDuplicatePreference),'readin');
    assert.equal(await page.evaluate(()=>{const event=new Event('close',{cancelable:true});window.dispatchEvent(event);return event.defaultPrevented;}),false);
    await page.evaluate(()=>document.getElementById('lexinote-test').click());
    await page.waitForFunction(()=>document.getElementById('lexinote-status').textContent.includes('测试成功'));
    console.log('43 DOM/data assertions plus settings save and test passed (simulated Zotero).');
  } finally {await browser.close();}
});
