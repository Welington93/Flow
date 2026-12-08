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
dailyDone:{},attacks:{}};save();}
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
document.getElementById('sendChat').onclick=()=>{const inp=document.getElementById('chatInput'); const q=inp.value.trim(); if(!q)return; S.chat.push({who:'me',text:q}); S.chat.push({who:'ai',text:aiReply(q)}); inp.value=''; save(); renderAll();};
document.getElementById('chatInput').addEventListener('keydown',e=>{if(e.key==='Enter')document.getElementById('sendChat').click()});
/* install + SW */
let deferred=null;
window.addEventListener('beforeinstallprompt',e=>{e.preventDefault(); deferred=e; document.getElementById('installBar').hidden=false;});
document.getElementById('installBtn').onclick=async()=>{if(deferred){deferred.prompt(); await deferred.userChoice; deferred=null; document.getElementById('installBar').hidden=true;}};
if('serviceWorker' in navigator){window.addEventListener('load',()=>{navigator.serviceWorker.register('./sw.js').then(r=>{r.addEventListener('updatefound',()=>{document.getElementById('updateBar').hidden=false;});}).catch(()=>{});});}
renderAll();
