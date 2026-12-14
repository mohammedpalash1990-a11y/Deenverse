#!/usr/bin/env python3
"""Add Deenverse own complete books (prophets + sahaba) book-reader structure.
Idempotent. Run only when no deploy is in progress."""
import pathlib, sys
p = pathlib.Path.home()/"workspace/deenverse-app/index.html"
s = p.read_text()
if "DV_BOOKS" in s:
    print("already applied"); sys.exit(0)

CSS = """
/* Deenverse complete books (own Bengali, chapter by chapter) */
.dvbook{display:flex;gap:14px;align-items:flex-start;background:var(--card);border:1px solid var(--line);border-radius:18px;padding:16px;margin:12px 0;box-shadow:0 6px 18px rgba(28,43,37,.06)}
.dvbook .cover{flex:0 0 64px;height:84px;border-radius:8px 14px 14px 8px;background:linear-gradient(160deg,#4c6b52,#2e4a36);color:#f3e5c3;display:flex;align-items:center;justify-content:center;font-size:1.7rem;box-shadow:inset 4px 0 0 rgba(0,0,0,.25)}
body.night .dvbook .cover{background:linear-gradient(160deg,#222,#000);color:#fff}
.dvbook h3{margin:2px 0 4px;font-size:1.08rem}
.dvbook p{margin:0 0 8px;color:var(--muted);font-size:.92rem;line-height:1.55}
.dvbook .prog{height:6px;background:var(--line);border-radius:99px;overflow:hidden;margin:8px 0}
.dvbook .prog i{display:block;height:100%;background:#c99a3c;border-radius:99px}
.toc-item{display:flex;gap:10px;align-items:center;width:100%;text-align:left;background:var(--card);border:1px solid var(--line);border-radius:14px;padding:12px 14px;margin:8px 0;font-family:inherit;font-size:.98rem;cursor:pointer;color:inherit}
.toc-item .no{flex:0 0 34px;height:34px;border-radius:50%;background:rgba(76,107,82,.12);display:flex;align-items:center;justify-content:center;font-weight:700;color:var(--green2,#4c6b52)}
body.night .toc-item .no{background:#222;color:#fff}
.toc-item .done{margin-left:auto;color:#4c6b52;font-weight:700}
.book-body{font-size:var(--dvbook-font,1.02rem);line-height:1.85}
.book-tools{display:flex;gap:8px;align-items:center;margin:10px 0;flex-wrap:wrap}
"""
assert "</style>" in s
s = s.replace("</style>", CSS + "</style>", 1)

# Books panel: own complete books at top
old = """    <h2 class="sec-title">সিরাত ও নবীদের জীবনীর বই</h2>"""
new = """    <h2 class="sec-title">Deenverse-এর পূর্ণাঙ্গ কিতাব (বিনামূল্যে)</h2>
    <p style="color:var(--muted)">নিচের দুটি কিতাব অ্যাপের ভিতরেই সম্পূর্ণ পড়া যাবে — অধ্যায় ধরে ধরে, নিজের ভাষায়, কোরআন ও হাদিসের সূত্রসহ। এগুলো Deenverse-এর নিজস্ব সংকলন; কোনো প্রকাশিত বইয়ের লেখা কপি করা হয়নি।</p>
    <div id="dvBooks"></div>
    <h2 class="sec-title">সিরাত ও নবীদের জীবনীর প্রসিদ্ধ বই</h2>"""
assert old in s; s = s.replace(old, new, 1)

# Sahaba view: book card at top
old = """    <div class="psearch"><input id="sahabaSearch\""""
new = """    <div id="sahabaBookCard"></div>
    <div class="psearch"><input id="sahabaSearch\""""
assert old in s; s = s.replace(old, new, 1)

# Book reader view after sahabi view
old = """  <section id="view-topics" class="view">"""
new = """  <section id="view-dvbook" class="view">
    <button class="btn ghost" id="dvBookBack" onclick="go('seerat')">‹ ফিরুন</button>
    <div id="dvBookDetail" style="margin-top:14px"></div>
  </section>

  <section id="view-topics" class="view">"""
assert old in s; s = s.replace(old, new, 1)

# bottom-nav tab mapping + popstate
s = s.replace("seerat:'seerat',prophet:'seerat',sahabi:'sahaba'",
              "seerat:'seerat',prophet:'seerat',sahabi:'sahaba',dvbook:(window.__dvBookTab||'seerat')", 1)
s = s.replace("else if(st.view==='sahabi'&&st.idx!=null)openSahabi(st.idx);",
              "else if(st.view==='sahabi'&&st.idx!=null)openSahabi(st.idx);\n    else if(st.view==='dvbook'&&st.book)openDvBook(st.book,st.ch);", 1)

JS = r"""
/* ---------- Deenverse complete books: prophets + sahaba, own Bengali ---------- */
function dvBookChapters(id){
  if(id==='prophets'){
    const chs=PROPHETS.map((pr,i)=>({title:pr[0],ar:pr[1],sub:'কোরআন '+(PROPHET_REFS[pr[0]]||'')+(PROPHET_BIO[i].brief?' • সংক্ষিপ্ত উল্লেখ':''),sum:PROPHET_BIO[i].sum,ev:PROPHET_BIO[i].ev,les:PROPHET_BIO[i].les,links:PROPHET_BIO[i].links}));
    chs.push({title:'রাসূলুল্লাহ ﷺ-এর জীবনপঞ্জি (সিরাত)',ar:'السيرة النبوية',sub:'জন্ম থেকে ইন্তেকাল — ধারাবাহিক ঘটনা',sum:'রাসূলুল্লাহ ﷺ-এর জীবনের প্রধান ঘটনাগুলো হিজরি সাল ধরে সাজানো, প্রতিটির সূত্রসহ।',ev:SEERAT.map(e=>[e[0]+' — '+e[1],e[2],e[3]]),les:['তাঁর সুন্নাহ ও চরিত্রই মুসলিমের আদর্শ।'],links:[['সূরা আল-আহযাব ৩৩:৪০',33,40],['সূরা আল-আম্বিয়া ২১:১০৭',21,107]]});
    return chs;
  }
  return SAHABA.map(sb=>({title:sb.bn,ar:sb.ar,sub:sb.title,sum:sb.sum,ev:sb.ev,les:sb.les,links:sb.links}));
}
const DV_BOOKS={
 prophets:{glyph:'ﷺ',title:'কিতাব: নবীদের জীবনী ও সিরাত',desc:'আদম (আ.) থেকে মুহাম্মদ ﷺ পর্যন্ত ২৫ নবী-রাসূলের জীবনী ও রাসূল ﷺ-এর সিরাত — মোট ২৬ অধ্যায়, কোরআনের সূত্রসহ। যাঁদের কথা কোরআনে সংক্ষেপে এসেছে, অধ্যায়ে তা স্পষ্ট লেখা আছে।',back:'seerat'},
 sahaba:{glyph:'رضي',title:'কিতাব: সাহাবীদের জীবনী',desc:'খুলাফায়ে রাশেদীন, আশারা মুবাশশারা, মহিলা সাহাবীসহ ২৭ সাহাবীর জীবনী — কোরআন ও সহীহ হাদিসের সূত্রসহ, বিতর্কিত বা দুর্বল বর্ণনা ছাড়া।',back:'sahaba'}
};
function dvProgress(id){try{return JSON.parse(localStorage.getItem('dv-book-'+id)||'{"read":[],"last":0}')}catch(e){return{read:[],last:0}}}
function dvSaveProgress(id,pr){try{localStorage.setItem('dv-book-'+id,JSON.stringify(pr))}catch(e){}}
function dvBookCard(id){
  const b=DV_BOOKS[id],total=dvBookChapters(id).length,pr=dvProgress(id);
  const pct=total?Math.round(pr.read.length/total*100):0;
  return `<div class="dvbook"><div class="cover">${b.glyph}</div><div style="flex:1">
   <h3>${b.title}</h3><p>${b.desc}</p>
   <p style="font-size:.85rem">মোট ${bnNum(total)} অধ্যায় • পড়া হয়েছে ${bnNum(pr.read.length)} অধ্যায় (${bnNum(pct)}%)</p>
   <div class="prog"><i style="width:${pct}%"></i></div>
   <button class="btn" onclick="openDvBook('${id}')">${pr.read.length?'পড়া চালিয়ে যান':'কিতাব পড়া শুরু করুন'}</button>
   <button class="btn ghost" onclick="openDvBook('${id}',-1)">সূচিপত্র</button></div></div>`;
}
function renderDvBooks(){
  const a=$('#dvBooks');if(a)a.innerHTML=dvBookCard('prophets')+dvBookCard('sahaba');
  const c=$('#sahabaBookCard');if(c)c.innerHTML=dvBookCard('sahaba');
}
function openDvBook(id,ch){
  const b=DV_BOOKS[id];if(!b)return;
  window.__dvBookTab=b.back;
  const state={view:'dvbook',book:id,ch:(ch==null?null:ch)};
  if(!navRestoring){const cur=history.state;if(!cur||JSON.stringify(cur)!==JSON.stringify(state))history.pushState(state,'','#dvbook-'+id+(ch!=null&&ch>=0?'-'+ch:''));}
  $('#dvBookBack').onclick=()=>go(b.back);
  const chs=dvBookChapters(id),pr=dvProgress(id);
  const font=parseFloat(localStorage.getItem('dv-book-font')||'1.02');
  if(ch==null)ch=pr.read.length?Math.min(pr.last,chs.length-1):-1;
  if(ch<0){
    $('#dvBookDetail').innerHTML=`<div class="bio-head"><div class="ar">${b.glyph}</div><h2>${b.title}</h2><p>${b.desc}</p>
     <p class="set-note">এটি Deenverse-এর নিজস্ব সংকলন — নিজের ভাষায় লেখা, প্রতিটি ঘটনার সূত্র দেওয়া আছে। প্রসিদ্ধ প্রকাশিত বইয়ের পুরো লেখা কপিরাইটের কারণে অ্যাপে দেওয়া হয়নি; সেগুলোর পরিচিতি বইসমূহ অংশে আছে, প্রকাশকের কাছ থেকে সংগ্রহ করুন।</p></div>
     <h3 class="sec-title">সূচিপত্র (${bnNum(chs.length)} অধ্যায়)</h3>
     ${chs.map((c,i)=>`<button class="toc-item" onclick="openDvBook('${id}',${i})"><span class="no">${bnNum(i+1)}</span><span><b>${c.title}</b><br><span style="color:var(--muted);font-size:.85rem">${c.sub||''}</span></span>${pr.read.includes(i)?'<span class="done">✓ পড়া</span>':''}</button>`).join('')}`;
  }else{
    const c=chs[ch];
    if(!pr.read.includes(ch))pr.read.push(ch);
    pr.last=ch;dvSaveProgress(id,pr);renderDvBooks();
    $('#dvBookDetail').innerHTML=`
     <p style="color:var(--muted);margin:0">${b.title} • অধ্যায় ${bnNum(ch+1)} / ${bnNum(chs.length)}</p>
     <div class="book-tools"><button class="btn ghost" onclick="openDvBook('${id}',-1)">সূচিপত্র</button>
      <button class="btn ghost" onclick="dvBookFont(-0.08,'${id}',${ch})">অ−</button>
      <button class="btn ghost" onclick="dvBookFont(0.08,'${id}',${ch})">অ+</button></div>
     <div class="book-body" style="--dvbook-font:${font}rem">
     <div class="bio-head"><div class="ar">${c.ar||''}</div><h2>${c.title}</h2><span class="bio-tag">${c.sub||''}</span><p>${c.sum}</p></div>
     <div class="bio-sec"><h3>প্রধান ঘটনা</h3>${c.ev.map(e=>`<div class="bio-ev"><b>${e[0]}</b><p>${e[1]}</p><span class="ref">সূত্র: ${e[2]}</span></div>`).join('')}</div>
     ${c.les&&c.les.length?`<div class="bio-sec"><h3>শিক্ষা</h3><ul>${c.les.map(l=>`<li>${l}</li>`).join('')}</ul></div>`:''}
     ${c.links&&c.links.length?`<div class="bio-sec"><h3>কোরআনে পড়ুন</h3><div class="bio-links">${c.links.map(l=>`<button onclick="openSurah(${l[1]},${l[2]})">${l[0]}</button>`).join('')}</div></div>`:''}
     </div>
     <div class="bio-nav">
      ${ch>0?`<button class="btn ghost" onclick="openDvBook('${id}',${ch-1})">‹ আগের অধ্যায়</button>`:'<span style="flex:1"></span>'}
      ${ch<chs.length-1?`<button class="btn" onclick="openDvBook('${id}',${ch+1})">পরের অধ্যায় ›</button>`:`<button class="btn" onclick="openDvBook('${id}',-1)">কিতাব শেষ — সূচিপত্র</button>`}
     </div>`;
  }
  showView('dvbook');
}
function dvBookFont(d,id,ch){
  let f=parseFloat(localStorage.getItem('dv-book-font')||'1.02')+d;
  f=Math.max(0.85,Math.min(1.5,f));localStorage.setItem('dv-book-font',String(f));
  openDvBook(id,ch);
}
renderDvBooks();
"""
anchor = "\nrenderSahaba();\n\n/* ---------- P1"
assert anchor in s
s = s.replace(anchor, "\nrenderSahaba();\n" + JS + "\n/* ---------- P1", 1)
p.write_text(s)
print("patched", len(s))
