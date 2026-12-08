/* Flow PWA v1 — single-page, offline-first, dados só no aparelho (localStorage). */
const KEY='flowPwaV1';
const BESTIARY=['Slime','Goblin','Morcego das Cavernas','Esqueleto','Orc','Fantasma','Harpia','Troll','Aranha Gigante','Golem','Lobo Sombrio','Serpente','Bruxa','Dragão Jovem'];
const GUARDIANS=[{land:'Vila',name:'Lobo Cinzento',hp:40},{land:'Floresta',name:'Aranha Tecelã',hp:70},{land:'Deserto',name:'Escorpião Dourado das Dunas',hp:140},{land:'Cidade Medieval',name:'Golem da Muralha',hp:200},{land:'Coração do Reino',name:'Dragão do Coração',hp:300}];
const LANDS=[{name:'Vila',x:180,y:620},{name:'Floresta',x:330,y:430},{name:'Deserto',x:620,y:360},{name:'Cidade Medieval',x:820,y:520},{name:'Coração do Reino',x:1000,y:220}];
const AREAS0=['Inglês','Espiritual','Movimento','Social','Trabalho','Preparação'];
function uid(){return Math.random().toString(36).slice(2,9)}
function todayStr(d){d=d||new Date();return d.toISOString().slice(0,10)}
function load(){try{return JSON.parse(localStorage.getItem(KEY))||null}catch(e){return null}}
function save(){localStorage.setItem(KEY,JSON.stringify(S))}
let S=load();
if(!S){S={xp:0,hp:100,mana:100,streak:0,destino:'Ter liberdade geográfica quando ficar velho: ganhar dinheiro pela internet e ganhar em dólar.',
areas:AREAS0.map(n=>({name:n,xp:0,minutes:0,last14:0})),
events:[], // começa vazio, sem agenda de exemplo
campaigns:[{id:uid(),title:'Inglês em 3 meses',final_goal:'Falar e entender inglês no dia a dia, sem travar, para trabalhar online e ganhar em dólar',missions:[
 {title:'Fundação: vocabulário e frases do dia a dia',area:'Inglês',target_hours:7,done_minutes:0,done:false},
 {title:'Ouvir e entender sem traduzir',area:'Inglês',target_hours:8,done_minutes:0,done:false},
 {title:'Falar sem travar: descrever o dia em inglês',area:'Inglês',target_hours:7,done_minutes:0,done:false},
 {title:'Ler e escrever em inglês',area:'Inglês',target_hours:8,done_minutes:0,done:false},
 {title:'Inglês do trabalho e da internet',area:'Inglês',target_hours:8,done_minutes:0,done:false},
 {title:'Viver em inglês no dia a dia',area:'Inglês',target_hours:7,done_minutes:0,done:false}]}],
finance:[],chat:[{who:'ai',text:'Oi! Sou a Muse do Flow. Seu destino é liberdade geográfica, ganhando em dólar. O que vamos comandar hoje?'}],
dailyDone:{},attacks:{},google:{connected:false,email:'',name:'',lastSync:null},
ai:{provider:'gemini',model:'gemini-3.8-flash',endpoint:'',apiKey:''},checkins:[],memories:[]};save();}
if(!S.google)S.google={connected:false,email:'',name:'',lastSync:null};
if(!S.ai)S.ai={provider:'gemini',model:'gemini-3.8-flash',endpoint:'',apiKey:''};
if(!S.checkins)S.checkins=[]; if(!S.memories)S.memories=[];
function level(){return Math.floor(S.xp/100)+1}
function areaOf(title){const t=(title||'').toLowerCase();
 if(/ingl|english/.test(t))return 'Inglês'; if(/ora|bíblia|biblia|espirit|medita/.test(t))return 'Espiritual';
 if(/capoeira|treino|flex|corr|movimento|academia/.test(t))return 'Movimento'; if(/amigo|família|familia|social|jogar/.test(t))return 'Social';
 if(/trabalh|trabalho/.test(t))return 'Trabalho'; if(/limp|faxina|organiz|arrum|prepar|prep/.test(t))return 'Preparação'; return 'Trabalho';}
function isMeal(t){return /caf[eé]|lanche|almo[çc]o|jantar|janta/.test((t||'').toLowerCase())}
function isSleep(t){return /dormir|sono|acordar/.test((t||'').toLowerCase())}
function isPrepMeal(t){return /prep.*(jantar|almo[çc]o|lanche|caf[eé])|prepar.*(refei|jantar|almo[çc]o)/i.test(t||'')}
function enemyFor(ev){if(isPrepMeal(ev.title))return 'Escassez'; if(isMeal(ev.title)&&!isPrepMeal(ev.title))return 'Fome';
 const h=Math.abs([...ev.title].reduce((a,c)=>a+c.charCodeAt(0),0)); return BESTIARY[h%BESTIARY.length];}
function kindOf(ev){if(isMeal(ev.title)||isSleep(ev.title))return 'recovery'; return 'battle';}
function daySeed(){const d=new Date();return d.getFullYear()*372+d.getMonth()*31+d.getDate()}
function dailyMissions(){ // renova todo dia, das áreas com menos minutos nos últimos 14 dias
 const sorted=[...S.areas].sort((a,b)=>a.last14-b.last14); const n=daySeed()%S.areas.length;
 const pick=[]; for(let i=0;i<3&&i<sorted.length;i++)pick.push(sorted[(n+i)%sorted.length]);
 return pick.map((a,i)=>({area:a.name,enemy:BESTIARY[(daySeed()+i*3)%BESTIARY.length],hp:10+i*5,done:!!S.dailyDone[todayStr()+'|'+a.name]}));}
/* ---------- mapa ---------- */
let scale=1,tx=0,ty=0,heroPos={x:620,y:360};
function renderMap(){
 const inner=document.getElementById('mapInner'); const evs=S.events.filter(e=>e.date===todayStr());
 let html=`<svg width="1200" height="800" style="position:absolute;inset:0"><path d="M180 620 L330 430 L620 360 L820 520 L1000 220" fill="none" stroke="#b98a2f" stroke-width="10" stroke-dasharray="18 10" opacity=".7"/><ellipse cx="600" cy="450" rx="520" ry="300" fill="#8fd19a" stroke="#4f9e5f" stroke-width="6"/><ellipse cx="620" cy="360" rx="180" ry="110" fill="#f2d492"/><ellipse cx="330" cy="430" rx="160" ry="100" fill="#57a866"/><ellipse cx="1000" cy="220" rx="130" ry="80" fill="#e8d8ff"/></svg>`;
 LANDS.forEach(l=>{html+=`<div class="land" data-land="${l.name}" style="left:${l.x}px;top:${l.y}px">${l.name}</div>`});
 const spots=evs.map((e,i)=>({e,x:200+((i*170)%800),y:520-((i*90)%300)}));
 spots.forEach(s=>{const k=kindOf(s.e);html+=`<div class="stop ${s.e.done?'done':''} ${k==='rec'?'rec':''}" data-ev="${s.e.id}" style="left:${s.x}px;top:${s.y}px">⚔️ ${s.e.title}</div>`; s.e._x=s.x; s.e._y=s.y;});
 dailyMissions().forEach((m,i)=>{const x=240+i*320,y=180; html+=`<div class="stop ${m.done?'done':''}" data-mission="${m.area}" style="left:${x}px;top:${y}px">🎯 ${m.area} · ${m.enemy}</div>`;});
 html+=`<div id="hero" class="${''}" style="left:${heroPos.x}px;top:${heroPos.y}px">🧙</div>`;
 inner.innerHTML=html; applyTransform();
 inner.querySelectorAll('.land').forEach(el=>el.onclick=()=>openLand(el.dataset.land));
 inner.querySelectorAll('.stop[data-ev]').forEach(el=>el.onclick=()=>{const ev=S.events.find(e=>e.id===el.dataset.ev); moveHeroTo(ev._x,ev._y,()=>openEvent(ev));});
 inner.querySelectorAll('.stop[data-mission]').forEach(el=>el.onclick=()=>openMission(el.dataset.mission));
}
function applyTransform(){const inner=document.getElementById('mapInner'); inner.style.transform=`translate(${tx}px,${ty}px) scale(${scale})`; document.getElementById('zoomPct').textContent=Math.round(scale*100)+'%';}
function moveHeroTo(x,y,cb){const h=document.getElementById('hero'); if(h){h.classList.add('walking');} heroPos={x,y}; const el=document.getElementById('hero'); if(el){el.style.left=x+'px'; el.style.top=y+'px';} setTimeout(()=>{if(h)h.classList.remove('walking'); cb&&cb();},1250);}
/* pan / zoom */
(function(){const w=document.getElementById('mapWrap'); let drag=null,pts=new Map(),pinch0=0;
 w.addEventListener('pointerdown',e=>{pts.set(e.pointerId,{x:e.clientX,y:e.clientY}); if(pts.size===1)drag={x:e.clientX,y:e.clientY,tx,ty}; if(pts.size===2){const a=[...pts.values()]; pinch0=Math.hypot(a[0].x-a[1].x,a[0].y-a[1].y);} w.setPointerCapture(e.pointerId);});
 w.addEventListener('pointermove',e=>{if(!pts.has(e.pointerId))return; pts.set(e.pointerId,{x:e.clientX,y:e.clientY});
  if(pts.size===2){const a=[...pts.values()]; const d=Math.hypot(a[0].x-a[1].x,a[0].y-a[1].y); if(pinch0){scale=Math.min(2.5,Math.max(.5,scale*d/pinch0)); pinch0=d; applyTransform();} return;}
  if(drag){tx=drag.tx+(e.clientX-drag.x); ty=drag.ty+(e.clientY-drag.y); applyTransform();}});
 const end=e=>{pts.delete(e.pointerId); if(pts.size<2)pinch0=0; if(pts.size===0)drag=null;};
 w.addEventListener('pointerup',end); w.addEventListener('pointercancel',end);
 w.addEventListener('wheel',e=>{e.preventDefault(); scale=Math.min(2.5,Math.max(.5,scale*(e.deltaY<0?1.1:.9))); applyTransform();},{passive:false});
 document.getElementById('zoomIn').onclick=()=>{scale=Math.min(2.5,scale*1.25);applyTransform()};
 document.getElementById('zoomOut').onclick=()=>{scale=Math.max(.5,scale/1.25);applyTransform()};
 document.getElementById('zoomPct').onclick=()=>{scale=1;tx=0;ty=0;applyTransform()};
 document.getElementById('resetView').onclick=()=>{scale=1;tx=0;ty=0;heroPos={x:620,y:360};renderMap()};
})();
/* ---------- modal / eventos ---------- */
function openModal(html){document.getElementById('modalCard').innerHTML=html; document.getElementById('modal').classList.add('open');}
document.getElementById('modal').onclick=e=>{if(e.target.id==='modal')e.target.classList.remove('open')};
function closeModal(){document.getElementById('modal').classList.remove('open')}
function openLand(name){const g=GUARDIANS.find(x=>x.land===name); openModal(`<h3>${name}</h3><p>${g?`Guardião: <b>${g.name}</b> — HP ${g.hp}`:'Terra do reino do Trickster.'}</p><p class="muted">Os Contrários racharam o Coração do Reino e o Trickster viaja sozinho para juntar os pedaços. Você comanda: cada botão é uma ordem.</p><button onclick="closeModal()">Voltar ao mapa</button>`);}
function openMission(area){const m=dailyMissions().find(x=>x.area===area); openModal(`<h3>🎯 Missão diária — ${area}</h3><p>Inimigo: <b>${m.enemy}</b> · HP ${m.hp}</p><p class="muted">Dano só dos minutos das tarefas: cada 5 minutos = 1 de dano. O tempo do evento não dá dano. Se não finalizar hoje, o inimigo ataca e você perde 10 XP.</p><button onclick="closeModal()">Voltar ao mapa</button>`);}
function openEvent(ev){
 const k=kindOf(ev); const enemy=enemyFor(ev);
 const dmg=Math.floor(ev.tasks.reduce((a,t)=>a+(t.done?(t.elapsed||0):0),0)/5);
 openModal(`<h3>${ev.title}</h3><p class="muted">${ev.start}–${ev.end} · ${ev.area} · ${k==='recovery'?'🌿 Recuperação de energia':`⚔️ Inimigo: ${enemy} · dano das tarefas: ${dmg}`}</p>
 <div class="row"><button onclick="playEvent('${ev.id}')">▶ Play ${ev.onTime===false?'':''}</button><button class="ghost" onclick="finishEvent('${ev.id}')">Concluir +20 XP</button><button class="ghost" onclick="closeModal()">Voltar ao mapa</button></div>
 <h4>Tarefas</h4><div id="taskList">${ev.tasks.map(t=>`<div class="task"><input type="checkbox" ${t.done?'checked':''} onchange="toggleTask('${ev.id}','${t.id}',this.checked)"><span style="flex:1">${t.title}</span><span>${t.elapsed||0} min</span><button class="ghost" onclick="add5('${ev.id}','${t.id}')">+5 min</button></div>`).join('')||'<p class="muted">Sem tarefas ainda.</p>'}</div>
 <div class="row"><input id="newTaskTitle" placeholder="Nova tarefa"><button onclick="addTask('${ev.id}')">Adicionar tarefa</button></div>
 <p class="muted">Play no horário +10 XP · concluir +20 XP · 5 min de tarefa = 1 de dano.</p>`);
}
window.closeModal=closeModal; window.playEvent=playEvent; window.finishEvent=finishEvent; window.toggleTask=toggleTask; window.addTask=addTask; window.add5=add5;
function playEvent(id){const ev=S.events.find(e=>e.id===id); if(!ev)return; const now=new Date(); const [h,m]=ev.start.split(':').map(Number); const start=new Date(); start.setHours(h,m,0,0); const late=(now-start)/60000; if(late>=-5&&late<=5){S.xp+=10; alert('Play no horário: +10 XP');} else {alert('Play registrado. Fora da tolerância de 5 min, sem +10 XP.');} save(); renderAll();}
function finishEvent(id){const ev=S.events.find(e=>e.id===id); if(!ev||ev.done)return; ev.done=true; S.xp+=20; const a=S.areas.find(x=>x.name===ev.area); if(a)a.xp+=20;
 if(kindOf(ev)==='recovery'){S.hp=Math.min(100,S.hp+20); S.mana=Math.min(100,S.mana+10); alert('Recuperação: +20 HP e +10 Mana');}
 else {S.hp=Math.max(0,S.hp-10); S.mana=Math.max(0,S.mana-5);}
 checkCampaign(ev.area); save(); renderAll(); closeModal();}
function toggleTask(evId,taskId,done){const ev=S.events.find(e=>e.id===evId); const t=ev.tasks.find(x=>x.id===taskId); t.done=done; if(done){const a=S.areas.find(x=>x.name===ev.area); if(a){a.minutes+=(t.elapsed||0); a.last14+=(t.elapsed||0);} const dm=dailyMissions().find(m=>m.area===ev.area); if(dm&&(t.elapsed||0)>=dm.hp*5){S.dailyDone[todayStr()+'|'+ev.area]=true; S.xp+=15; alert('Missão diária vencida: +15 XP');}}
 save(); renderAll(); openEvent(ev);}
function add5(evId,taskId){const ev=S.events.find(e=>e.id===evId); const t=ev.tasks.find(x=>x.id===taskId); t.elapsed=(t.elapsed||0)+5; save(); openEvent(ev); renderAll();}
function addTask(evId){const v=document.getElementById('newTaskTitle').value.trim(); if(!v)return; const ev=S.events.find(e=>e.id===evId); ev.tasks.push({id:uid(),title:v,elapsed:0,done:false}); save(); openEvent(ev); renderAll();}
function checkCampaign(area){S.campaigns.forEach(c=>{const m=c.missions.find(x=>!x.done); if(!m||m.area!==area)return; const a=S.areas.find(x=>x.name===area); m.done_minutes=Math.floor((a?a.minutes:0)/60*60); // minutos da área contam para a missão ativa
 if(m.done_minutes>=m.target_hours*60){m.done=true; S.xp+=30; alert(`Missão de campanha concluída: ${m.title} (+30 XP)`); if(c.missions.every(x=>x.done)){S.xp+=100; alert('Campanha concluída! +100 XP');}}});}
/* ---------- render ---------- */
function renderAll(){
 document.getElementById('todayLabel').textContent=new Date().toLocaleDateString('pt-BR',{weekday:'long',day:'numeric',month:'long'});
 document.getElementById('xpPill').textContent=S.xp+' XP'; document.getElementById('levelPill').textContent='Nv '+level();
 document.getElementById('hpText').textContent=S.hp+'/100'; document.getElementById('hpBar').style.width=S.hp+'%';
 document.getElementById('manaText').textContent=S.mana+'/100'; document.getElementById('manaBar').style.width=S.mana+'%';
 const sel=document.getElementById('evArea'); sel.innerHTML=S.areas.map(a=>`<option>${a.name}</option>`).join('');
 renderMap();
 document.getElementById('dailyBox').innerHTML='<div class="card"><h3>🎯 Missões diárias — renovam todo dia</h3>'+dailyMissions().map(m=>`<p>${m.done?'✅':'⚔️'} <b>${m.area}</b> — ${m.enemy} · HP ${m.hp} ${m.done?'(vencida)':'— se não finalizar, ataca: −10 XP'}</p>`).join('')+'</div>';
 document.getElementById('destinoText').textContent=S.destino; document.getElementById('destinoInput').value=S.destino;
 document.getElementById('campaignBox').innerHTML=S.campaigns.map(c=>`<div class="card"><h3>${c.title}</h3><p class="muted">Objetivo: ${c.final_goal}</p>${c.missions.map((m,i)=>`<p>${m.done?'✅':(i===c.missions.findIndex(x=>!x.done)?'▶️':'🔒')} ${m.title} — ${m.area} · ${Math.floor(m.done_minutes/60)}h/${m.target_hours}h · +30 XP</p>`).join('')}</div>`).join('');
 document.getElementById('areasBox').innerHTML='<div class="card"><h3>⭐ Atributos / Áreas</h3>'+S.areas.map(a=>`<p><b>${a.name}</b> — ${a.xp} XP · ${a.minutes} min de tarefas</p>`).join('')+'</div>';
 const gold=S.finance.reduce((s,f)=>s+(f.type==='in'?f.value:-f.value),0);
 document.getElementById('goldText').textContent='R$ '+gold.toFixed(2);
 document.getElementById('finList').innerHTML=S.finance.slice().reverse().map(f=>`<div class="card"><b>${f.desc}</b> — ${f.type==='in'?'+':'−'} R$ ${f.value.toFixed(2)} · ${f.cat}</div>`).join('');
 document.getElementById('chatBox').innerHTML=S.chat.map(m=>`<div class="msg ${m.who}">${m.text}</div>`).join('');
 renderMemory(); updateAiMode();
}
document.getElementById('addEventBtn').onclick=()=>{const t=document.getElementById('evTitle').value.trim(); if(!t)return alert('Dê um título ao evento.');
 S.events.push({id:uid(),date:todayStr(),title:t,start:document.getElementById('evStart').value,end:document.getElementById('evEnd').value,area:document.getElementById('evArea').value||areaOf(t),tasks:[],done:false}); save(); renderAll();};
document.getElementById('saveDestino').onclick=()=>{S.destino=document.getElementById('destinoInput').value; save(); renderAll();};
document.getElementById('addCampBtn').onclick=()=>{const t=document.getElementById('campTitle').value.trim(); if(!t)return; S.campaigns.push({id:uid(),title:t,final_goal:document.getElementById('campGoal').value||'',missions:[]}); save(); renderAll();};
document.getElementById('addAreaBtn').onclick=()=>{const v=document.getElementById('newArea').value.trim(); if(!v)return; S.areas.push({name:v,xp:0,minutes:0,last14:0}); save(); renderAll();};
document.getElementById('addFinBtn').onclick=()=>{const v=parseFloat(document.getElementById('finVal').value); if(!v)return; S.finance.push({desc:document.getElementById('finDesc').value||'Lançamento',value:v,type:document.getElementById('finType').value,cat:document.getElementById('finCat').value||'Geral'}); S.xp+=10; save(); renderAll();};
document.querySelectorAll('nav button').forEach(b=>b.onclick=()=>{document.querySelectorAll('nav button').forEach(x=>x.classList.remove('active')); b.classList.add('active'); document.querySelectorAll('.tab').forEach(t=>t.classList.remove('active')); document.getElementById('tab-'+b.dataset.tab).classList.add('active');});
function aiReply(q){const t=q.toLowerCase(); const m=t.match(/lan[cç]ar gasto (\d+(?:[.,]\d+)?)\s*(.*)/);
 if(m){const v=parseFloat(m[1].replace(',','.')); S.finance.push({desc:'Gasto via Muse',value:v,type:'out',cat:(m[2]||'Geral').trim()||'Geral'}); S.xp+=10; save(); renderAll(); return `Lancei a saída de R$ ${v.toFixed(2)} (${(m[2]||'Geral').trim()}). +10 XP.`;}
 const em=t.match(/criar evento (.+?) (\d{1,2}:\d{2}) (\d{1,2}:\d{2})/);
 if(em){S.events.push({id:uid(),date:todayStr(),title:em[1].trim(),start:em[2],end:em[3],area:areaOf(em[1]),tasks:[],done:false}); save(); renderAll(); return `Criei o evento “${em[1].trim()}” hoje, ${em[2]}–${em[3]}.`;}
 if(/sono|dormi/.test(t))return 'Obrigado pelo relato do sono. Anotei: sono é recuperação de energia (+20 HP / +10 Mana quando concluído). Como você acordou hoje, de 1 a 5?';
 if(/destino/.test(t))return 'Seu destino é: '+S.destino;
 return 'Entendi. Posso lançar gastos, criar eventos e te lembrar das missões de hoje: '+dailyMissions().map(x=>x.area).join(', ')+'. O que você quer comandar agora?';}
/* ---------- Muse: IA local (offline) + IA online (opcional, com chave) ---------- */
function aiHasKey(){return !!(S.ai&&S.ai.apiKey)}
function aiMode(){return (aiHasKey()&&navigator.onLine)?'online':'local'}
function updateAiMode(){
 const pill=document.getElementById('aiModePill'); if(!pill)return;
 if(aiMode()==='online'){pill.textContent='IA online · '+(S.ai.model||S.ai.provider);}
 else{pill.textContent=aiHasKey()?'Muse local (offline — sem internet agora)':'Muse local (offline — sem chave de IA)';}
 const st=document.getElementById('aiStatus'); if(st)st.textContent=aiHasKey()?('Chave salva neste aparelho · provedor '+S.ai.provider+' · modelo '+(S.ai.model||'(padrão)')+'. Para trocar, cole a nova chave e salve.'):'Nenhuma chave salva. Sem chave, a Muse responde com a assistente local.';
}
function buildAIContext(){
 const gold=S.finance.reduce((s,f)=>s+(f.type==='in'?f.value:-f.value),0);
 const evs=S.events.filter(e=>e.date===todayStr()).map(e=>`${e.start} ${e.title} (${e.area})${e.done?' [feito]':''}`).join('; ')||'nenhum evento hoje';
 const ck=S.checkins.slice(-7).map(c=>`${c.date} ${c.time||''} energia ${c.energy}/5${c.note?' — '+c.note:''}`).join('; ')||'nenhum check-in de energia registrado';
 const fin=S.finance.slice(-10).map(f=>`${f.desc}: ${f.type==='in'?'+':'−'}R$ ${f.value.toFixed(2)} (${f.cat})`).join('; ')||'nenhum lançamento';
 return `Você é a Muse, assistente pessoal do Flow, um painel diário em RPG. Responda em português, de forma curta, prática e encorajadora, como uma companheira de jornada.
Destino do usuário: ${S.destino}
Nível ${level()} · ${S.xp} XP · sequência ${S.streak} dias · HP ${S.hp}/100 · Mana ${S.mana}/100.
Áreas: ${S.areas.map(a=>`${a.name} ${a.xp} XP, ${a.minutes} min`).join('; ')}.
Eventos de hoje: ${evs}.
Missões diárias de hoje: ${dailyMissions().map(m=>`${m.area} vs ${m.enemy} (HP ${m.hp})${m.done?' vencida':''}`).join('; ')}.
Últimos check-ins de energia: ${ck}.
Finanças (saldo Ouro R$ ${gold.toFixed(2)}; últimos lançamentos: ${fin}).
Campanhas: ${S.campaigns.map(c=>`${c.title}: ${c.missions.filter(m=>m.done).length}/${c.missions.length} missões`).join('; ')}.
Memórias que o usuário pediu para lembrar: ${S.memories.join('; ')||'nenhuma'}.
Se ele pedir para lançar gasto ou criar evento, responda confirmando e diga o que seria lançado/criado; o app executa esses comandos simples localmente quando escritos como "lançar gasto 37 mercado" ou "criar evento Inglês 14:00 15:00".`;
}
async function callOnlineAI(q){
 const ctx=buildAIContext();
 if(S.ai.provider==='anthropic'){
  const r=await fetch('https://api.anthropic.com/v1/messages',{method:'POST',headers:{'Content-Type':'application/json','x-api-key':S.ai.apiKey,'anthropic-version':'2023-06-01','anthropic-dangerous-direct-browser-access':'true'},body:JSON.stringify({model:S.ai.model||'claude-sonnet-4-20250514',max_tokens:600,system:ctx,messages:[{role:'user',content:q}]})});
  if(!r.ok)throw new Error('Anthropic '+r.status); const j=await r.json();
  return (j.content||[]).map(b=>b.text||'').join('');
 }
 if(S.ai.provider==='gemini'){
  const model=S.ai.model||'gemini-3.8-flash';
  const r=await fetch(`https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent?key=${encodeURIComponent(S.ai.apiKey)}`,{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({system_instruction:{parts:[{text:ctx}]},contents:[{parts:[{text:q}]}]})});
  if(!r.ok)throw new Error('Gemini '+r.status); const j=await r.json();
  return (((j.candidates||[])[0]||{}).content||{parts:[]}).parts.map(p=>p.text||'').join('');
 }
 const base=(S.ai.endpoint||'https://api.openai.com/v1').replace(/\/$/,'');
 const r=await fetch(base+'/chat/completions',{method:'POST',headers:{'Content-Type':'application/json','Authorization':'Bearer '+S.ai.apiKey},body:JSON.stringify({model:S.ai.model||'gpt-4o-mini',messages:[{role:'system',content:ctx},{role:'user',content:q}],temperature:0.7})});
 if(!r.ok)throw new Error('API '+r.status); const j=await r.json();
 return (j.choices&&j.choices[0]&&j.choices[0].message&&j.choices[0].message.content)||'';
}
async function sendChatMessage(){
 const inp=document.getElementById('chatInput'); const q=inp.value.trim(); if(!q)return;
 S.chat.push({who:'me',text:q}); inp.value=''; save(); renderAll();
 if(aiMode()==='online'){
  try{
   const reply=await callOnlineAI(q);
   if(!reply.trim())throw new Error('resposta vazia');
   S.chat.push({who:'ai',text:reply}); save(); renderAll(); return;
  }catch(err){
   S.chat.push({who:'sys',text:'Não consegui falar com a IA online agora ('+(err.message||'erro')+'). Respondi com a assistente local — tente de novo quando voltar a internet.'});
  }
 }else{
  S.chat.push({who:'sys',text:aiHasKey()?'Sem internet agora — respondi com a assistente local. Os dados continuam salvos no aparelho.':'Sem chave de IA configurada — respondi com a assistente local (offline). Para usar IA online, coloque a chave em ⚙️ IA online abaixo.'});
 }
 S.chat.push({who:'ai',text:aiReply(q)}); save(); renderAll();
}
document.getElementById('sendChat').onclick=sendChatMessage;
document.getElementById('chatInput').addEventListener('keydown',e=>{if(e.key==='Enter')sendChatMessage()});
document.getElementById('clearChatBtn').onclick=()=>{S.chat=[{who:'ai',text:'Oi! Sou a Muse do Flow. O que vamos comandar hoje?'}]; save(); renderAll();};
/* voz: ouvir (falar) e escutar (microfone) */
document.getElementById('micBtn').onclick=()=>{
 const SR=window.SpeechRecognition||window.webkitSpeechRecognition;
 if(!SR){alert('Reconhecimento de voz não disponível neste aparelho/navegador. Digite sua mensagem.'); return;}
 if(!navigator.onLine){alert('O microfone precisa de internet para reconhecer a voz. Digite sua mensagem — o resto funciona offline.'); return;}
 const rec=new SR(); rec.lang='pt-BR'; rec.interimResults=false; rec.maxAlternatives=1;
 rec.onresult=e=>{document.getElementById('chatInput').value=e.results[0][0].transcript; sendChatMessage();};
 rec.onerror=()=>alert('Não entendi o áudio. Tente de novo ou digite.');
 rec.start();
};
document.getElementById('speakBtn').onclick=()=>{
 if(!('speechSynthesis' in window)){alert('Leitura em voz alta não disponível neste aparelho.'); return;}
 const last=[...S.chat].reverse().find(m=>m.who==='ai'); if(!last)return;
 const u=new SpeechSynthesisUtterance(last.text); u.lang='pt-BR'; speechSynthesis.cancel(); speechSynthesis.speak(u);
};
/* energia: check-in rápido */
document.querySelectorAll('#energyRow button').forEach(b=>b.onclick=()=>{
 const note=prompt('Quer anotar algo sobre como está se sentindo? (opcional)')||'';
 S.checkins.push({date:todayStr(),time:new Date().toTimeString().slice(0,5),energy:Number(b.dataset.energy),note});
 if(S.checkins.length>60)S.checkins=S.checkins.slice(-60);
 save(); renderAll();
});
/* memória dela */
function renderMemory(){
 const box=document.getElementById('memoryBox'); if(!box)return;
 const facts=[
  `Destino: ${S.destino}`,
  `Nível ${level()} · ${S.xp} XP · sequência de ${S.streak} dia(s) · HP ${S.hp}/100 · Mana ${S.mana}/100`,
  `Áreas: ${S.areas.map(a=>`${a.name} (${a.xp} XP)`).join(', ')}`,
  `Energia: ${S.checkins.length?('último check-in '+S.checkins[S.checkins.length-1].energy+'/5 em '+S.checkins[S.checkins.length-1].date):'nenhum check-in ainda'}`,
  `Missões de hoje: ${dailyMissions().map(m=>m.area+(m.done?' ✅':'')).join(', ')}`
 ];
 box.innerHTML=facts.map(f=>`<div class="memItem"><span>📌 ${f}</span></div>`).join('')
  +S.memories.map((m,i)=>`<div class="memItem"><span>💭 ${m}</span><button class="ghost" onclick="forgetMemory(${i})">✕ esquecer</button></div>`).join('');
 const last=S.checkins[S.checkins.length-1];
 const el=document.getElementById('energyLast'); if(el)el.textContent=last?`Último check-in: energia ${last.energy}/5 em ${last.date} às ${last.time||''}${last.note?' — '+last.note:''}`:'Nenhum check-in ainda. Toque num número acima para registrar como está sua energia.';
}
window.forgetMemory=i=>{S.memories.splice(i,1); save(); renderAll();};
document.getElementById('addMemoryBtn').onclick=()=>{
 const v=document.getElementById('newMemory').value.trim(); if(!v)return;
 S.memories.push(v); document.getElementById('newMemory').value=''; save(); renderAll();
};
/* IA online: chave só no aparelho */
document.getElementById('saveAiBtn').onclick=()=>{
 S.ai={provider:document.getElementById('aiProvider').value,model:document.getElementById('aiModel').value.trim()||'gemini-3.8-flash',endpoint:document.getElementById('aiEndpoint').value.trim(),apiKey:document.getElementById('aiKey').value.trim()};
 save(); updateAiMode(); alert(S.ai.apiKey?'Chave salva só neste aparelho. A Muse passa a usar a IA online quando houver internet.':'Chave vazia — nada salvo. A Muse continua local.');
};
document.getElementById('clearAiBtn').onclick=()=>{
 S.ai.apiKey=''; document.getElementById('aiKey').value=''; save(); updateAiMode(); alert('Chave apagada deste aparelho. A Muse voltou a ser só local.');
};
/* preencher o formulário de IA com o que já está salvo */
(function fillAiForm(){document.getElementById('aiProvider').value=S.ai.provider||'openai'; document.getElementById('aiModel').value=S.ai.model||''; document.getElementById('aiEndpoint').value=S.ai.endpoint||'';})();
/* ---------- Google Agenda (opcional, só no APK configurado) ---------- */
const GOOGLE_CLIENT_PLACEHOLDER='YOUR_GOOGLE_OAUTH_CLIENT_ID.apps.googleusercontent.com';
/* Client ID do Google (Web) — TROCAR PELO REAL em capacitor.config.json (plugins.GoogleAuth.serverClientId) E AQUI. Ver GOOGLE_SETUP.md. */
const GOOGLE_CLIENT_ID='YOUR_GOOGLE_OAUTH_CLIENT_ID.apps.googleusercontent.com';
function googlePlugin(){try{return (window.Capacitor&&window.Capacitor.Plugins&&window.Capacitor.Plugins.GoogleAuth)||null}catch(e){return null}}
function googleConfigured(){return !!(GOOGLE_CLIENT_ID&&GOOGLE_CLIENT_ID!==GOOGLE_CLIENT_PLACEHOLDER)}
function renderGoogleStatus(){
 const st=document.getElementById('googleStatus'); if(!st)return;
 st.textContent=S.google.connected?`Conectado como ${S.google.name||S.google.email} (${S.google.email}). Eventos da agenda aparecem no mapa e ficam salvos offline.`:'Não conectado. Sem login, o Flow funciona só com os eventos que você criar aqui — tudo salvo no aparelho, offline.';
 document.getElementById('googleLastSync').textContent=S.google.lastSync?('Última sincronização: '+new Date(S.google.lastSync).toLocaleString('pt-BR')):'Nunca sincronizado.';
 document.getElementById('googleSyncBtn').disabled=!S.google.connected;
}
function gcalToEvent(it){
 const s=it.start&&(it.start.dateTime||it.start.date); const e=it.end&&(it.end.dateTime||it.end.date);
 if(!s)return null; const d=new Date(s); if(isNaN(d))return null;
 const pad=n=>String(n).padStart(2,'0');
 return {id:'gcal-'+it.id,gcalId:it.id,source:'google',date:d.toISOString().slice(0,10),title:it.summary||'(sem título)',
  start:s.length>10?s.slice(11,16):'09:00',end:e?(e.length>10?e.slice(11,16):'10:00'):'10:00',
  area:areaOf(it.summary||''),tasks:[],done:false};
}
async function fetchCalendarEvents(accessToken){
 const now=new Date(); const max=new Date(now.getTime()+30*24*3600*1000);
 const url='https://www.googleapis.com/calendar/v3/calendars/primary/events?singleEvents=true&orderBy=startTime&maxResults=250&timeMin='+encodeURIComponent(now.toISOString())+'&timeMax='+encodeURIComponent(max.toISOString());
 const r=await fetch(url,{headers:{Authorization:'Bearer '+accessToken}});
 if(!r.ok)throw new Error('Google Agenda respondeu '+r.status);
 const j=await r.json();
 return (j.items||[]).map(gcalToEvent).filter(Boolean);
}
async function syncCalendar(silent){
 if(!S.google.connected){if(!silent)alert('Entre com o Google primeiro na aba Conta.'); return 0;}
 if(!navigator.onLine){if(!silent)alert('Sem internet agora. Os eventos da agenda já salvos continuam aparecendo offline.'); return -1;}
 const G=googlePlugin(); if(!G){if(!silent)alert('Login com Google disponível só no APK, depois de configurar o Client ID (veja GOOGLE_SETUP.md).'); return 0;}
 try{
  const auth=await G.refresh();
  const evs=await fetchCalendarEvents(auth.accessToken);
  S.events=S.events.filter(e=>e.source!=='google'); // sincronização: substitui os da agenda, mantém os manuais
  evs.forEach(e=>S.events.push(e));
  S.google.lastSync=new Date().toISOString(); save(); renderAll(); renderGoogleStatus();
  if(!silent)alert(`Agenda sincronizada: ${evs.length} evento(s) dos próximos 30 dias no mapa.`);
  return evs.length;
 }catch(err){ if(!silent)alert('Não consegui sincronizar agora. Os eventos já salvos continuam no mapa offline.'); return -1; }
}
async function googleSignIn(){
 if(!navigator.onLine){alert('Sem internet agora — o login com Google precisa de internet uma vez. O resto do Flow continua offline.'); return;}
 const G=googlePlugin();
 if(!G){alert('Login com Google disponível só no APK. No navegador, crie os eventos manualmente — eles ficam salvos offline.'); return;}
 if(!googleConfigured()){alert('Falta configurar o Client ID do Google (GOOGLE_SETUP.md). O desenvolvedor precisa criar o OAuth Client ID no Google Cloud e rebuildar o APK. Enquanto isso, o Flow continua normal, offline, com eventos manuais.'); return;}
 try{
  const u=await G.signIn();
  S.google={connected:true,email:u.email||'',name:u.name||'',lastSync:S.google.lastSync}; save(); renderGoogleStatus();
  await syncCalendar(true);
 }catch(err){alert('Login cancelado ou falhou. Nada mudou — o Flow continua offline com seus eventos manuais.');}
}
async function googleSignOut(){
 const G=googlePlugin(); try{if(G)await G.signOut();}catch(e){}
 S.google={connected:false,email:'',name:'',lastSync:S.google.lastSync}; save(); renderGoogleStatus();
}
document.getElementById('googleSignInBtn').onclick=googleSignIn;
document.getElementById('googleSignOutBtn').onclick=googleSignOut;
document.getElementById('googleSyncBtn').onclick=()=>syncCalendar(false);
/* ---------- offline ---------- */
function updateOfflineBar(){
 const bar=document.getElementById('offlineBar'); if(bar)bar.hidden=navigator.onLine;
 const sync=document.getElementById('googleSyncBtn'); if(sync&&S.google.connected)sync.disabled=!navigator.onLine;
}
window.addEventListener('online',()=>{updateOfflineBar(); if(S.google.connected)syncCalendar(true);});
window.addEventListener('offline',updateOfflineBar);
/* install + SW */
let deferred=null;
window.addEventListener('beforeinstallprompt',e=>{e.preventDefault(); deferred=e; document.getElementById('installBar').hidden=false;});
document.getElementById('installBtn').onclick=async()=>{if(deferred){deferred.prompt(); await deferred.userChoice; deferred=null; document.getElementById('installBar').hidden=true;}};
if('serviceWorker' in navigator){window.addEventListener('load',()=>{navigator.serviceWorker.register('./sw.js').then(r=>{r.addEventListener('updatefound',()=>{document.getElementById('updateBar').hidden=false;});}).catch(()=>{});});}
renderAll();
renderGoogleStatus();
updateOfflineBar();
if(S.google.connected&&navigator.onLine)syncCalendar(true); // volta online: traz eventos novos/alterados; offline, usa o cache local
