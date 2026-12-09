/* Flow APK/PWA v2 — Cards primeiro, mapa em aquarela, missões diárias em botão.
   Offline-first, dados só no aparelho (localStorage). Sem Campanha/Atributos na UI
   (os dados antigos de campanhas, se existirem no aparelho, são preservados, só não são exibidos). */
const KEY='flowPwaV1';
const VIEW_KEY='flow-timeline-view'; /* 'cards' | 'mapa' — padrão Cards */
const BESTIARY=['Slime','Goblin','Morcego das Cavernas','Esqueleto','Orc','Fantasma','Harpia','Troll','Aranha Gigante','Golem','Lobo Sombrio','Serpente','Bruxa','Dragão Jovem'];
const ENEMY_EMOJI={Slime:'🟢',Goblin:'👺',Esqueleto:'💀',Orc:'👹',Fantasma:'👻',Harpia:'🦅',Troll:'🧌',Golem:'🗿',Bruxa:'🧙‍♀️','Dragão Jovem':'🐉',default:'👹'};
const GUARDIANS=[{land:'Vila',name:'Lobo Cinzento',hp:40},{land:'Floresta',name:'Aranha Tecelã',hp:70},{land:'Deserto',name:'Escorpião Dourado das Dunas',hp:140},{land:'Cidade Medieval',name:'Golem da Muralha',hp:200},{land:'Coração do Reino',name:'Dragão do Coração',hp:300}];
/* A arte real do Flow (assets/): a pintura em aquarela do reino (realm-map-top.webp, 1920x1280, 3:2) é o fundo do mapa; os lugares, os biomas, as cenas de batalha, os interiores e o Trickster são os desenhos de verdade do Flow, não ovais nem emoji. As coordenadas abaixo são as do Flow (espaço em % sobre a pintura). */
const REALM_MAP_STOPS=[{x:13,y:82,label:'Vila'},{x:30,y:58,label:'Floresta'},{x:50,y:36,label:'Deserto'},{x:76,y:55,label:'Cidade Medieval'},{x:89,y:13,label:'Coração do Reino'}];
const REGION_LABELS=[{x:16,y:33,t:'FLORESTA'},{x:50,y:17.5,t:'DESERTO'},{x:87,y:43,t:'MONTANHAS'},{x:75.3,y:40,t:'CIDADE'},{x:11,y:64,t:'VILA'},{x:89,y:21,t:'CORAÇÃO'}];
const ACTIVITY_PLACES=[
 {name:'Biblioteca',x:74,y:49,icon:'📚',skill:'Intelectual',words:['estud','ingles','english','aprendizado','leitura','livro','curso','aula','programac','faculdade','escola','redac'],spots:[{name:'Biblioteca',x:74,y:47},{name:'Escola',x:70,y:54},{name:'Torre do Sábio',x:79,y:45},{name:'Arquivo Real',x:75,y:55}]},
 {name:'Capela',x:20,y:48,icon:'🕯️',skill:'Espiritual',words:['espiritual','biblia','orac','igreja','culto','devocional','meditac'],spots:[{name:'Capela',x:20,y:48},{name:'Ermida',x:33,y:38},{name:'Clareira Sagrada',x:26,y:64},{name:'Fonte Santa',x:13,y:58}]},
 {name:'Arena de Treino',x:90,y:70,icon:'⚔️',skill:'Movimento',words:['movimento','treino','capoeira','academia','exercic','corrida','caminhada','esporte','fisico','natac','ciclismo','musculac','alongamento'],spots:[{name:'Arena de Treino',x:90,y:70},{name:'Campo de Armas',x:85,y:63},{name:'Pista Verde',x:93,y:78},{name:'Colina do Vento',x:96,y:60}]},
 {name:'Oficina',x:72,y:61,icon:'🔨',skill:'Trabalho',words:['trabalho','plantao','servico','emprego','expediente'],spots:[{name:'Oficina',x:69,y:61},{name:'Ferreiro',x:84,y:62},{name:'Guilda',x:76,y:66},{name:'Armazém',x:68,y:48}]},
 {name:'Taverna',x:10,y:78,icon:'🍻',skill:'Social',words:['social','amigos','familia','visita','festa','encontro','jogar','jogos'],spots:[{name:'Taverna',x:9,y:76},{name:'Praça da Vila',x:14,y:84},{name:'Salão de Jogos',x:18,y:72},{name:'Varanda',x:6,y:86}]},
 {name:'Mercado',x:52,y:80,icon:'🧺',skill:'Preparação',words:['alimentac','mercado','compra','feira','almoco','jantar','lanche','cozinh','comida'],spots:[{name:'Mercado',x:52,y:80},{name:'Feira Livre',x:46,y:74},{name:'Celeiro',x:58,y:86},{name:'Horta Grande',x:48,y:88}]},
 {name:'Casa',x:15,y:88,icon:'🏠',skill:'Preparação',words:['sono','dormir','descanso','preparac','limpeza','arrumar','organiz','banho'],spots:[{name:'Casa',x:16,y:90},{name:'Cabana',x:20,y:80},{name:'Pousada',x:5,y:70},{name:'Quintal',x:11,y:93}]},
 {name:'Tesouro',x:80,y:54,icon:'💰',skill:'Financeiro',words:['financeiro','financ','banco','contas','pagamento','dinheiro','orcamento','divida','investimento'],spots:[{name:'Tesouro',x:82,y:54},{name:'Banco',x:79,y:61},{name:'Casa da Moeda',x:83,y:47},{name:'Cofre Real',x:71,y:64}]},
 {name:'Jardim',x:38,y:68,icon:'🌿',skill:'Emocional',words:['emocional','terapia','psicolog','medico','consulta','saude','dentista'],spots:[{name:'Jardim',x:38,y:68},{name:'Pomar',x:44,y:76},{name:'Fonte',x:31,y:74},{name:'Bosque Calmo',x:41,y:58}]}];
const PLACE_INTERIORS={Biblioteca:'interior-biblioteca.webp',Capela:'interior-capela.webp','Arena de Treino':'interior-arena.webp',Oficina:'interior-oficina.webp',Taverna:'interior-taverna.webp',Mercado:'interior-mercado.webp',Casa:'interior-casa.webp',Tesouro:'interior-tesouro.webp',Jardim:'interior-jardim.webp'};
const BIOME_BY_LAND={Vila:'biome-planicie.webp',Floresta:'biome-floresta.webp',Deserto:'biome-deserto.webp','Cidade Medieval':'biome-cidade.webp','Coração do Reino':'biome-montanha.webp'};
const AREAS0=['Inglês','Espiritual','Movimento','Social','Trabalho','Preparação'];
function uid(){return Math.random().toString(36).slice(2,9)}
function todayStr(d){d=d||new Date();const p=n=>String(n).padStart(2,'0');return d.getFullYear()+'-'+p(d.getMonth()+1)+'-'+p(d.getDate())}
function esc(s){return String(s==null?'':s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))}
function load(){try{return JSON.parse(localStorage.getItem(KEY))||null}catch(e){return null}}
function save(){try{localStorage.setItem(KEY,JSON.stringify(S))}catch(e){}}
let S=load();
if(!S){S={xp:0,hp:100,mana:100,streak:0,destino:'Ter liberdade geográfica quando ficar velho: ganhar dinheiro pela internet e ganhar em dólar.',
areas:AREAS0.map(n=>({name:n,xp:0,minutes:0,last14:0})),
events:[], /* começa vazio, sem agenda de exemplo e sem tarefas pré-definidas */
campaigns:[],finance:[],chat:[{who:'ai',text:'Oi! Sou a Muse do Flow. O que vamos comandar hoje?'}],
dailyDone:{},attacks:{},dayBonus:{},google:{connected:false,email:'',name:'',lastSync:null},
ai:{provider:'gemini',model:'gemini-3.8-flash',endpoint:'',apiKey:''},checkins:[],memories:[],
minutesLog:{},dailyTasks:{},lastFocus:null,settings:{dark:false}};save();}
if(!S.google)S.google={connected:false,email:'',name:'',lastSync:null};
if(!S.ai)S.ai={provider:'gemini',model:'gemini-3.8-flash',endpoint:'',apiKey:''};
if(!S.checkins)S.checkins=[]; if(!S.memories)S.memories=[];
if(!S.minutesLog)S.minutesLog={}; if(!S.dailyTasks)S.dailyTasks={};
if(!S.dailyDone)S.dailyDone={}; if(!S.attacks)S.attacks={}; if(!S.dayBonus)S.dayBonus={};
if(!S.settings)S.settings={dark:false};
if(!S.campaigns)S.campaigns=[]; /* dados antigos preservados; sem UI */
/* migração: tarefas antigas (elapsed em minutos, sem timer) → elapsedSec */
S.events.forEach(ev=>{(ev.tasks||[]).forEach(t=>{if(t.elapsedSec==null){t.elapsedSec=(t.elapsed||0)*60;delete t.elapsed;} t.running=false; t.startedAt=null; if(t.creditedMin==null)t.creditedMin=0;})});
Object.values(S.dailyTasks).forEach(list=>list.forEach(t=>{if(t.elapsedSec==null){t.elapsedSec=(t.elapsed||0)*60;delete t.elapsed;} t.running=false; t.startedAt=null; if(t.creditedMin==null)t.creditedMin=0;}));
function level(){return Math.floor(S.xp/100)+1}
function power(){return level()*10+S.streak*2+Math.floor(S.xp/50)}
function areaOf(title){const t=(title||'').toLowerCase();
 if(/ingl|english/.test(t))return 'Inglês'; if(/ora|bíblia|biblia|espirit|medita/.test(t))return 'Espiritual';
 if(/capoeira|treino|flex|corr|movimento|academia/.test(t))return 'Movimento'; if(/amigo|família|familia|social|jogar/.test(t))return 'Social';
 if(/trabalh|trabalho/.test(t))return 'Trabalho'; if(/limp|faxina|organiz|arrum|prepar|prep/.test(t))return 'Preparação'; return 'Trabalho';}
function isMeal(t){return /caf[eé]|lanche|almo[çc]o|jantar|janta/.test((t||'').toLowerCase())}
function isSleep(t){return /dormir|sono/.test((t||'').toLowerCase())}
function isWake(t){return /acordar/.test((t||'').toLowerCase())}
function isPrepMeal(t){return /prep.*(jantar|almo[çc]o|lanche|caf[eé])|prepar.*(refei|jantar|almo[çc]o|lanche|caf[eé])/i.test(t||'')}
function isPauseTitle(t){return /pausa/.test((t||'').toLowerCase())}
function kindOf(ev){if(isSleep(ev.title)||isWake(ev.title))return 'special'; if(isMeal(ev.title)&&!isPrepMeal(ev.title))return 'recovery'; return 'battle';}
/* Inimigos de RPG de verdade (bestiário). Refeição e sono não têm inimigo. */
function enemyFor(ev){if(kindOf(ev)!=='battle')return null;
 const h=Math.abs([...ev.title].reduce((a,c)=>a+c.charCodeAt(0),0)); return BESTIARY[h%BESTIARY.length];}
function enemyEmoji(name){return ENEMY_EMOJI[name]||ENEMY_EMOJI.default;}
/* O lugar é definido só pelo nome do evento (tipo de atividade/habilidade), como no Flow: cada lugar tem um ponto no mapa e estabelecimentos (spots) que os eventos ocupam em ordem de horário; evento sem lugar fica no Acampamento da Estrada. */
function fold(s){return (s||'').toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g,'');}
function activityPlace(name){const hay=fold(name); return ACTIVITY_PLACES.find(p=>p.words.some(w=>hay.includes(w)))||null;}
function placeFor(ev){const p=activityPlace(ev.title);
 if(p)return {place:p.name,icon:p.icon,skill:p.skill,theme:p.name};
 return {place:'Acampamento',icon:'⛺',skill:'Livre',theme:'Acampamento da Estrada'};}
/* A cena de batalha do card é o desenho em aquarela de verdade do Flow (assets/scene-<bucket>.webp), um por tipo de atividade; refeições e sono são recuperação, sem inimigo. */
function sceneBucket(title,area){const t=fold((title||'')+' '+(area||''));
 if(/oracao|rezar|biblia|espiritual|medita/.test(t))return 'oracao';
 if(/dormir|sono|deitar/.test(t))return 'preparar-dormir';
 if(/hidro|natacao|nadar|piscina|mergulh/.test(t))return 'hidro';
 if(/cozinha/.test(t)&&/organiz|arrum|limp|faxina|guardar/.test(t))return 'organizar-cozinha';
 if(/limp|organiz|arrum|faxina|casa|quintal|cozinha.*limp/.test(t))return 'limpeza';
 if(/prepar|pronto|adiant/.test(t)&&!/comida|receita|cozinh|almoco|jantar|refeicao|lanche/.test(t))return 'preparacao';
 if(/cozinh|cozinhar|comida|receita|(prepar|prep\b).*(comida|almoco|jantar|refeicao|lanche)|fazer.*(almoco|jantar|comida)/.test(t))return 'cozinha';
 if(/flex|treino|exerc|capoeira|corrida|academia|movimento|alongamento|ginastica|pilates|yoga|musculacao|caminhada|danca|funcional|jiu|boxe|muay|karate|judo|luta/.test(t))return 'treino';
 if(/ingles|estud|leitura|ler\b|aula|curso|programacao|codigo|aprend/.test(t))return 'estudo';
 if(/trabalho|reuniao|projeto|computador|escritorio/.test(t))return 'trabalho';
 if(/levar|buscar|escola|dirigir|mercado|comprar|banco|consulta|medico|dentista/.test(t))return 'deslocamento';
 if(/descans|pausa|relax|banho/.test(t))return 'descanso';
 if(/comer|almocar|almoco|jantar|janta|cafe da manha|lanche|refeicao/.test(t))return 'refeicao';
 return 'geral';}
function sceneFor(ev){
 if(isSleep(ev.title))return 'assets/scene-preparar-dormir-recuperacao.webp';
 if(isMeal(ev.title)&&!isPrepMeal(ev.title))return 'assets/scene-refeicao-recuperacao.webp';
 const b=sceneBucket(ev.title,ev.area);
 return 'assets/scene-'+(b==='geral'?'geral-livre':b)+'.webp';}
/* ---------- minutos / últimos 14 dias ---------- */
function last14Minutes(area){let total=0; const now=new Date();
 for(let i=0;i<14;i++){const d=new Date(now.getTime()-i*864e5); const k=todayStr(d); total+=((S.minutesLog[k]||{})[area]||0);}
 if(total===0){const a=S.areas.find(x=>x.name===area); return a?a.last14||0:0;}
 return total;}
function logMinutes(area,min){if(!min)return; const k=todayStr(); S.minutesLog[k]=S.minutesLog[k]||{}; S.minutesLog[k][area]=(S.minutesLog[k][area]||0)+min;}
/* ---------- missões diárias ---------- */
function daySeed(d){d=d||new Date();return d.getFullYear()*372+d.getMonth()*31+d.getDate()}
function missionsFor(dateStr){ /* renova todo dia, das 3 áreas com menos minutos nos últimos 14 dias */
 const sorted=[...S.areas].sort((a,b)=>last14Minutes(a.name)-last14Minutes(b.name));
 const n=daySeed(new Date(dateStr+'T12:00:00'))%Math.max(1,S.areas.length);
 const pick=[]; for(let i=0;i<3&&i<sorted.length;i++)pick.push(sorted[(n+i)%sorted.length]);
 return pick.map((a,i)=>{const key=dateStr+'|'+a.name; const tasks=S.dailyTasks[key]||[];
  const mins=tasks.reduce((s,t)=>s+taskMinutes(t),0);
  const dmg=Math.floor(mins/5); const hp=10+i*5;
  return {area:a.name,enemy:BESTIARY[(daySeed(new Date(dateStr+'T12:00:00'))+i*3)%BESTIARY.length],hp,dmg,done:!!S.dailyDone[key],tasks,key};});}
function dailyMissions(){return missionsFor(todayStr())}
/* Se não finalizou no dia, o inimigo ataca: −10 XP da área (uma vez por dia). */
function settleYesterday(){
 const y=new Date(Date.now()-864e5); const ys=todayStr(y);
 if(S.attacks[ys+'|settled'])return;
 missionsFor(ys).forEach(m=>{if(!m.done){S.xp=Math.max(0,S.xp-10); const a=S.areas.find(x=>x.name===m.area); if(a)a.xp=Math.max(0,a.xp-10);}});
 S.attacks[ys+'|settled']=true; save();}
settleYesterday();
/* ---------- timers de tarefa (de verdade) ---------- */
function taskMinutes(t){const extra=t.running&&t.startedAt?(Date.now()-t.startedAt)/1000:0; return (t.elapsedSec+extra)/60}
function taskSeconds(t){return t.elapsedSec+(t.running&&t.startedAt?(Date.now()-t.startedAt)/1000:0)}
function fmtTask(sec){sec=Math.max(0,Math.floor(sec)); const h=Math.floor(sec/3600),m=Math.floor(sec%3600/60),s=sec%60;
 return h>0?h+':'+String(m).padStart(2,'0')+':'+String(s).padStart(2,'0'):String(m).padStart(2,'0')+':'+String(s).padStart(2,'0');}
function freezeTask(t){if(t.running&&t.startedAt){t.elapsedSec+=(Date.now()-t.startedAt)/1000; t.startedAt=null;} t.running=false;}
function findTask(loc){ /* loc: "ev:<id>" ou "ms:<date|area>" */
 const parts=loc.split(':'); const kind=parts[0], id=parts.slice(1).join(':');
 if(kind==='ev'){const ev=S.events.find(e=>e.id===id); return ev?{list:ev.tasks,ev}:null;}
 const list=S.dailyTasks[id]||(S.dailyTasks[id]=[]); return {list,missionKey:id};}
function taskArea(loc){const f=findTask(loc); if(!f)return 'Trabalho';
 if(f.ev)return f.ev.area; return f.missionKey.split('|')[1];}
function damageOfEvent(ev){return Math.floor((ev.tasks||[]).filter(t=>!isPauseTitle(t.title)).reduce((s,t)=>s+taskMinutes(t),0)/5)}
function eventTaskMinutes(ev){return (ev.tasks||[]).filter(t=>!isPauseTitle(t.title)).reduce((s,t)=>s+taskMinutes(t),0)}
/* checkpoint: congela o tempo corrido e salva, sem parar o timer */
setInterval(()=>{let changed=false;
 S.events.forEach(ev=>(ev.tasks||[]).forEach(t=>{if(t.running){t.elapsedSec+=(Date.now()-t.startedAt)/1000; t.startedAt=Date.now(); changed=true;}}));
 Object.values(S.dailyTasks).forEach(list=>list.forEach(t=>{if(t.running){t.elapsedSec+=(Date.now()-t.startedAt)/1000; t.startedAt=Date.now(); changed=true;}}));
 if(changed)save();},15000);
window.addEventListener('beforeunload',()=>{S.events.forEach(ev=>(ev.tasks||[]).forEach(t=>{if(t.running){t.elapsedSec+=(Date.now()-t.startedAt)/1000; t.startedAt=Date.now();}})); save();});

/* ---------- ações de tarefa ---------- */
function toggleTaskRun(loc,taskId,btn){
 const f=findTask(loc); if(!f)return; const t=f.list.find(x=>x.id===taskId); if(!t||t.done)return;
 if(t.running){freezeTask(t);} else {t.running=true; t.startedAt=Date.now();}
 save(); if(btn)btn.textContent=t.running?'⏸ Pausar':'▶ Play';
 const timeEl=document.querySelector('[data-task-time="'+loc+'|'+taskId+'"]'); if(timeEl)timeEl.textContent=fmtTask(taskSeconds(t));
 updateDamageLabels();}
function toggleTaskDone(loc,taskId,checked){
 const f=findTask(loc); if(!f)return; const t=f.list.find(x=>x.id===taskId); if(!t)return;
 if(t.running)freezeTask(t);
 const area=taskArea(loc); const a=S.areas.find(x=>x.name===area);
 const mins=taskMinutes(t);
 if(checked&&!t.done){t.done=true; const add=Math.max(0,mins-(t.creditedMin||0)); t.creditedMin=mins;
  if(a){a.minutes+=add;} logMinutes(area,add);}
 else if(!checked&&t.done){t.done=false; const sub=t.creditedMin||0; t.creditedMin=0;
  if(a){a.minutes=Math.max(0,a.minutes-sub);} logMinutes(area,-sub);}
 save(); checkMissionComplete(loc); checkDayComplete(); renderAll();}
function addTaskTo(loc,title){
 const f=findTask(loc); if(!f)return; const v=(title||'').trim(); if(!v)return;
 f.list.push({id:uid(),title:v,elapsedSec:0,done:false,running:false,startedAt:null,creditedMin:0});
 save(); renderAll();}
function editTaskTime(loc,taskId){
 const f=findTask(loc); if(!f)return; const t=f.list.find(x=>x.id===taskId); if(!t)return;
 const cur=Math.round(taskMinutes(t));
 const v=prompt('Tempo da tarefa "'+t.title+'" (minutos):',String(cur)); if(v==null)return;
 const n=parseFloat(String(v).replace(',','.')); if(isNaN(n)||n<0)return;
 const wasRunning=t.running; if(wasRunning)freezeTask(t);
 t.elapsedSec=n*60; if(wasRunning){t.running=true; t.startedAt=Date.now();}
 save(); renderAll();}
function checkMissionComplete(loc){
 if(!loc.startsWith('ms:'))return;
 const key=loc.slice(3); const m=dailyMissions().find(x=>x.key===key); if(!m||m.done)return;
 if(m.dmg>=m.hp){S.dailyDone[key]=true; S.xp+=15; const a=S.areas.find(x=>x.name===m.area); if(a)a.xp+=15;
  save(); setTimeout(()=>alert('Missão diária vencida: '+m.area+' derrotou o '+m.enemy+'! +15 XP'),50);}}
/* ---------- ações de evento ---------- */
function evStatus(ev){const now=new Date(); if(ev.cancelled)return 'cancelled'; if(ev.done)return 'done';
 const s=toDate(ev.start), e=toDate(ev.end);
 if(now>=s&&now<e)return 'now'; if(now>=e)return 'late'; return 'next';}
function toDate(hm){const d=new Date(); const p=(hm||'09:00').split(':'); d.setHours(+p[0],+p[1],0,0); return d;}
function playEvent(id){const ev=S.events.find(e=>e.id===id); if(!ev||ev.done||ev.cancelled)return;
 if(ev.played){alert('Play já registrado para este evento.'); return;}
 const now=new Date(); const late=(now-toDate(ev.start))/60000;
 ev.played=true; ev.playedAt=now.toISOString();
 if(late>=-5&&late<=5){S.xp+=10; const a=S.areas.find(x=>x.name===ev.area); if(a)a.xp+=10; alert('Play no horário: +10 XP');}
 else alert('Play registrado. Fora da tolerância de 5 min, sem +10 XP (só o XP de concluir, +20).');
 save(); renderAll();}
function finishEvent(id){const ev=S.events.find(e=>e.id===id); if(!ev||ev.done||ev.cancelled)return;
 ev.done=true; S.xp+=20; const a=S.areas.find(x=>x.name===ev.area); if(a)a.xp+=20;
 if(kindOf(ev)==='recovery'){S.hp=Math.min(100,S.hp+20); S.mana=Math.min(100,S.mana+10); alert('Recuperação: +20 HP e +10 Mana');}
 else {S.hp=Math.max(0,S.hp-10); S.mana=Math.max(0,S.mana-5);}
 save(); checkDayComplete(); renderAll();}
function cancelEvent(id){const ev=S.events.find(e=>e.id===id); if(!ev)return; ev.cancelled=!ev.cancelled; save(); renderAll();}
function deleteEvent(id){if(!confirm('Apagar este evento? Os minutos e o XP já ganhos não são tirados.'))return;
 S.events=S.events.filter(e=>e.id!==id); save(); renderAll();}
function checkDayComplete(){
 const k=todayStr(); if(S.dayBonus[k])return;
 const evs=S.events.filter(e=>e.date===k&&!e.cancelled&&kindOf(e)!=='special');
 if(!evs.length)return;
 if(evs.every(e=>e.done)){S.dayBonus[k]=true; S.xp+=30; S.streak+=1;
  save(); setTimeout(()=>alert('Todos os eventos do dia concluídos! +30 XP e +1 dia de sequência 🔥'),50);}}
function updateDamageLabels(){
 document.querySelectorAll('[data-ev-dmg]').forEach(el=>{const ev=S.events.find(e=>e.id===el.dataset.evDmg); if(ev)el.textContent='Dano das tarefas: '+damageOfEvent(ev);});
 document.querySelectorAll('[data-ms-dmg]').forEach(el=>{const m=dailyMissions().find(x=>x.key===el.dataset.msDmg); if(m)el.textContent='Dano: '+m.dmg+' / HP '+m.hp;});}
/* ---------- render: tarefas (mesmo bloco em cards e missões) ---------- */
function taskRowHTML(loc,t){
 return `<div class="task ${t.done?'done':''}">
  <input type="checkbox" ${t.done?'checked':''} onchange="toggleTaskDone('${loc}','${t.id}',this.checked)" aria-label="Concluir tarefa">
  <span class="tTitle">${esc(t.title)}</span>
  <button class="ghost tTimeBtn" data-task-time="${loc}|${t.id}" onclick="editTaskTime('${loc}','${t.id}')" title="Toque para editar o tempo">${fmtTask(taskSeconds(t))}</button>
  <button class="ghost tPlay" onclick="toggleTaskRun('${loc}','${t.id}',this)" ${t.done?'disabled':''}>${t.running?'⏸ Pausar':'▶ Play'}</button>
 </div>`;}
function tasksBlockHTML(loc,list){
 return `<div>${list.map(t=>taskRowHTML(loc,t)).join('')||'<p class="muted">Sem tarefas ainda.</p>'}</div>
 <div class="row"><input data-newtask="${loc}" placeholder="Nova tarefa" style="flex:1"><button class="ghost" onclick="addTaskFromInput('${loc}')">＋ Tarefa</button></div>
 <p class="muted">Timer de verdade: play conta os minutos ao vivo. Toque no tempo para editar. Pausa não conta. 5 min de tarefa = 1 de dano.</p>`;}
function addTaskFromInput(loc){const inp=document.querySelector('[data-newtask="'+loc+'"]'); if(!inp)return; addTaskTo(loc,inp.value);}
/* ---------- render: Cards ---------- */
function todayEvents(){return S.events.filter(e=>e.date===todayStr()).slice().sort((a,b)=>(a.start||'').localeCompare(b.start||''));}
function cardStatusPill(ev){const s=evStatus(ev);
 if(s==='done')return '<span class="statusPill done">✅ Concluído</span>';
 if(s==='cancelled')return '<span class="statusPill cancelled">✕ Cancelado</span>';
 if(s==='now')return '<span class="statusPill now">▶ Agora</span>';
 if(s==='late')return '<span class="statusPill late">⏰ Em atraso</span>';
 return '<span class="statusPill">🕐 '+esc(ev.start)+'–'+esc(ev.end)+'</span>';}
function eventCardHTML(ev){
 const k=kindOf(ev); const enemy=enemyFor(ev); const p=placeFor(ev);
 const st=evStatus(ev); const dim=(st==='done'||st==='cancelled')?' dim':'';
 const art=k==='recovery'
  ?`<div class="cardArt rec"><img class="sceneImg" src="${sceneFor(ev)}" alt="" draggable="false"><span class="placeTag">${p.icon} ${esc(p.place)}</span><span class="enemyTag">🌿 Recuperação · +20 HP / +10 Mana</span></div>`
  :`<div class="cardArt"><img class="sceneImg" src="${sceneFor(ev)}" alt="" draggable="false"><span class="placeTag">${p.icon} ${esc(p.place)}</span><span class="enemyTag">⚔️ ${esc(enemy)} · <span data-ev-dmg="${ev.id}">Dano das tarefas: ${damageOfEvent(ev)}</span></span></div>`;
 return `<article class="eventCard${dim} ${st==='now'?'now':''}" id="card-${ev.id}" data-ev="${ev.id}">
  ${art}
  <div class="cardBody">
   <h3>${esc(ev.title)}</h3>
   <p class="muted">${esc(ev.start)}–${esc(ev.end)} · ${esc(ev.area)} · ${esc(p.skill)} ${cardStatusPill(ev)}</p>
   <div class="liveTimer" data-ev-timer="${ev.id}"></div>
   <div class="progress"><i data-ev-prog="${ev.id}" style="width:0%"></i></div>
   <div class="row">
    <button onclick="playEvent('${ev.id}')" ${ev.done||ev.cancelled?'disabled':''}>▶ Play ${ev.played?'(registrado)':''}</button>
    <button class="ghost" onclick="finishEvent('${ev.id}')" ${ev.done||ev.cancelled?'disabled':''}>✓ Concluir +20 XP</button>
    <button class="ghost" onclick="cancelEvent('${ev.id}')">${ev.cancelled?'↩ Restaurar':'✕ Cancelar'}</button>
    <button class="ghost danger" onclick="deleteEvent('${ev.id}')">🗑 Apagar</button>
   </div>
   <h4>Tarefas</h4>
   ${tasksBlockHTML('ev:'+ev.id,ev.tasks||[])}
   <p class="muted">Play no horário +10 XP · concluir +20 XP · o tempo do evento não conta para XP, só o das tarefas.</p>
  </div></article>`;}
function specialCardHTML(kind,title,time,sub){
 const art=kind==='wake'
  ?`<div class="cardArt rec"><img class="sceneImg" src="assets/scene-geral-livre.webp" alt="" draggable="false"><span class="placeTag">🚪 Partida</span><span class="enemyTag">🗺️ O dia começa aqui</span></div>`
  :`<div class="cardArt rec"><img class="sceneImg" src="assets/scene-preparar-dormir-recuperacao.webp" alt="" draggable="false"><span class="placeTag">🏠 Chegada</span><span class="enemyTag">🌿 Dormir é recuperação</span></div>`;
 return `<article class="eventCard" id="card-${kind}">${art}
  <div class="cardBody"><h3>${esc(title)}</h3>
  <p class="muted">${esc(time)} · ${esc(sub)}</p>
  <p class="muted">${kind==='wake'?'Ponto de partida do dia — sem play, sem timer, sem conclusão.':'Ponto de chegada do dia — sem play, sem timer, sem conclusão.'}</p>
  </div></article>`;}
function renderCards(){
 const list=document.getElementById('cardsList'); const evs=todayEvents();
 const wake=evs.find(e=>isWake(e.title)); const sleep=evs.find(e=>isSleep(e.title));
 const middle=evs.filter(e=>!isWake(e.title)&&!isSleep(e.title));
 let html='';
 const first=middle[0]||evs[0];
 html+=specialCardHTML('wake','Acordar',first?first.start:'06:00','Partida · início do primeiro evento do dia');
 html+=middle.map(eventCardHTML).join('');
 if(sleep)html+=specialCardHTML('sleep','Dormir',sleep.start+'–'+sleep.end,'Chegada · '+sleep.start+'–'+sleep.end);
 else{const last=middle[middle.length-1]; html+=specialCardHTML('sleep','Dormir',last?last.end:'21:30','Chegada · fim do dia');}
 if(!evs.length)html+='<div class="card"><h3>Nenhum evento hoje</h3><p class="muted">Crie eventos na aba Calendário ou sincronize sua agenda na aba Conta. O app começa vazio, sem eventos de exemplo.</p></div>';
 list.innerHTML=html;
 renderDailyButton();}
/* foco no card de agora: só rolagem, 80 ms e de novo aos 750 ms, uma vez por dia/card */
function focusNowCard(){
 const evs=todayEvents().filter(e=>!isWake(e.title)&&!isSleep(e.title)&&!e.cancelled);
 const now=new Date();
 let target=evs.find(e=>now>=toDate(e.start)&&now<toDate(e.end))
  ||evs.find(e=>toDate(e.start)>now)||evs[evs.length-1];
 if(!target)return;
 const cardId='card-'+target.id; const k=todayStr();
 if(S.lastFocus&&S.lastFocus.date===k&&S.lastFocus.card===cardId)return;
 S.lastFocus={date:k,card:cardId}; save();
 const go=()=>{const el=document.getElementById(cardId); if(el)el.scrollIntoView({behavior:'smooth',block:'start'});};
 setTimeout(go,80); setTimeout(go,750);}
/* ---------- render: missões diárias (botão) ---------- */
function renderDailyButton(){
 const btn=document.getElementById('dailyBtn'); const ms=dailyMissions();
 const done=ms.filter(m=>m.done).length;
 const open=!document.getElementById('dailyList').hidden;
 btn.textContent='🎯 Missões diárias: '+ms.length+' missões, '+done+' vencidas — '+(open?'fechar':'abrir');
 const box=document.getElementById('dailyList');
 box.innerHTML=ms.map(m=>`<div class="card"><h3>🎯 ${esc(m.area)} — ${m.done?'✅ vencida':('⚔️ '+esc(m.enemy)+' · HP '+m.hp)}</h3>
  <p class="muted" data-ms-dmg="${m.key}">Dano: ${m.dmg} / HP ${m.hp}</p>
  <div class="progress"><i style="width:${Math.min(100,Math.round(m.dmg/m.hp*100))}%"></i></div>
  ${m.done?'<p class="muted">Missão vencida hoje. +15 XP já contados.</p>':tasksBlockHTML('ms:'+m.key,m.tasks)}
  <p class="muted">Renova todo dia, das 3 áreas com menos minutos nos últimos 14 dias. Se não finalizar hoje, o inimigo ataca: −10 XP da área.</p></div>`).join('');}

/* ---------- mapa em aquarela (SVG) ---------- */
let scale=1,tx=0,ty=0,heroPos={x:156,y:656},followMode=false,walkIdx=-1,userTookControl=false;
function mapStops(){const use=new Map(); const evs=todayEvents().filter(e=>!isWake(e.title)&&!isSleep(e.title));
 const road=evs.filter(e=>!activityPlace(e.title)); let roadIdx=0;
 return evs.map(e=>{
  const p=activityPlace(e.title);
  if(!p){const frac=road.length?((roadIdx+0.5)/road.length):0.5; roadIdx++;
   const seg=frac*(REALM_MAP_STOPS.length-1), i0=Math.min(REALM_MAP_STOPS.length-2,Math.floor(seg)), f=seg-i0;
   const a=REALM_MAP_STOPS[i0], b=REALM_MAP_STOPS[i0+1];
   const x=(a.x+(b.x-a.x)*f)/100*1200, y=(a.y+(b.y-a.y)*f)/100*800;
   return {ev:e,place:null,spot:{name:'Acampamento da Estrada',x:x/1200*100,y:y/800*100},x,y};}
  const n=use.get(p.name)||0; use.set(p.name,n+1);
  const spot=p.spots[Math.min(n,p.spots.length-1)];
  let sx=spot.x, sy=spot.y;
  if(n>=p.spots.length){const k=n-p.spots.length+1; sx=Math.min(96,Math.max(4,sx+((k%3)-1)*6)); sy=Math.min(94,Math.max(6,sy+Math.floor(k/3)*5));}
  return {ev:e,place:p,spot:{name:spot.name,x:sx,y:sy},x:sx/100*1200,y:sy/100*800};});}
function renderMap(){
 const inner=document.getElementById('mapInner');
 const labels=REGION_LABELS.map(l=>`<text x="${l.x/100*1200}" y="${l.y/100*800}" text-anchor="middle" font-size="24" font-weight="700" fill="#43331d" stroke="rgba(247,236,210,0.88)" stroke-width="4" paint-order="stroke" style="letter-spacing:0.14em;font-family:Georgia,'Times New Roman',serif">${l.t}</text>`).join('');
 let html=`<img class="mapPainting" src="assets/realm-map-top.webp" alt="Mapa do reino" draggable="false">
 <svg width="1200" height="800" viewBox="0 0 1200 800" class="mapLabels" aria-hidden="true">${labels}
 <g transform="translate(64 66)"><circle r="28" fill="rgba(247,236,210,0.92)" stroke="#8a6a34" stroke-width="2"/><circle r="22" fill="none" stroke="#b28c4e" stroke-width="1" opacity="0.7"/><polygon points="0,-20 5,0 0,20 -5,0" fill="#b03a2e"/><polygon points="-20,0 0,-5 20,0 0,5" fill="#6f5c39"/><text y="-35" text-anchor="middle" font-size="16" font-weight="700" fill="#43331d" stroke="rgba(247,236,210,0.88)" stroke-width="3" paint-order="stroke" style="font-family:Georgia,'Times New Roman',serif">N</text></g></svg>`;
 REALM_MAP_STOPS.forEach(st=>{html+=`<button class="jstop" data-land="${st.label}" style="left:${st.x/100*1200}px;top:${st.y/100*800}px" aria-label="${st.label}"><span class="jdot"></span><span class="jlabel">${st.label}</span></button>`;});
 const stops=mapStops();
 stops.forEach((st,i)=>{const k=kindOf(st.ev); const stat=evStatus(st.ev);
  html+=`<div class="stop ${stat==='done'?'done':''} ${stat==='now'?'now':''} ${k==='recovery'?'rec':''}" data-stop="${i}" style="left:${st.x}px;top:${st.y}px"><span class="stopTitle">${esc(st.ev.title)}</span><span class="emblem">${st.place?st.place.icon:'\u26FA'}</span><small>${esc(st.spot.name)}</small></div>`;});
 html+=`<div id="hero" style="left:${heroPos.x}px;top:${heroPos.y}px"><img id="heroImg" src="assets/trickster-iso.webp" alt="Trickster" draggable="false"></div>`;
 inner.innerHTML=html; applyTransform();
 inner.querySelectorAll('.jstop').forEach(el=>el.onclick=()=>openLand(el.dataset.land));
 inner.querySelectorAll('.stop').forEach(el=>el.onclick=()=>{const st=stops[+el.dataset.stop]; if(!st)return; walkIdx=+el.dataset.stop; moveHeroTo(st.x,st.y,false); openPointCard(st.ev,placeFor(st.ev));});
 updateMapLabel();}
function applyTransform(){const inner=document.getElementById('mapInner'); if(!inner)return;
 inner.style.transform=`translate(${tx}px,${ty}px) scale(${scale})`;
 const pct=document.getElementById('zoomPct'); if(pct)pct.textContent=Math.round(scale*100)+'%';}
function fitScale(){const w=document.getElementById('mapWrap'); if(!w)return 1; return Math.min(w.clientWidth/1200,w.clientHeight/800);}
function fitMap(){scale=fitScale(); const w=document.getElementById('mapWrap');
 tx=(w.clientWidth-1200*scale)/2; ty=(w.clientHeight-800*scale)/2; applyTransform();}
function centerOnHero(){const w=document.getElementById('mapWrap'); if(!w)return;
 tx=w.clientWidth/2-heroPos.x*scale; ty=w.clientHeight/2-heroPos.y*scale; applyTransform();}
function setHeroWalking(w){const img=document.getElementById('heroImg'); const h=document.getElementById('hero'); if(!img||!h)return;
 if(w){img.src='assets/trickster-iso-walk.webp';} else {img.src='assets/trickster-iso.webp';}}
function moveHeroTo(x,y,walk){heroPos={x,y}; followMode=true; userTookControl=false;
 const el=document.getElementById('hero'); if(el){el.classList.add('walking'); el.style.left=x+'px'; el.style.top=y+'px'; setHeroWalking(true);}
 centerOnHero(); setTimeout(()=>{const h=document.getElementById('hero'); if(h){h.classList.remove('walking'); setHeroWalking(false);}},1250);}
/* A câmera segue o Trickster durante a caminhada; arrastar/pinçar devolve o controle ao usuário. */
setInterval(()=>{if(followMode&&!userTookControl)centerOnHero();},100);
/* pan / zoom — pinça com o centro entre os dois dedos */
(function(){const w=document.getElementById('mapWrap'); if(!w)return;
 let drag=null,pts=new Map(),pinch0=0,pinchMid=null,pinchScale0=1;
 function wrapPoint(cx,cy){const r=w.getBoundingClientRect(); return {x:cx-r.left,y:cy-r.top};}
 w.addEventListener('pointerdown',e=>{pts.set(e.pointerId,{x:e.clientX,y:e.clientY});
  if(pts.size===1)drag={x:e.clientX,y:e.clientY,tx,ty};
  if(pts.size===2){const a=[...pts.values()]; pinch0=Math.hypot(a[0].x-a[1].x,a[0].y-a[1].y); pinchMid={x:(a[0].x+a[1].x)/2,y:(a[0].y+a[1].y)/2}; pinchScale0=scale;}
  try{w.setPointerCapture(e.pointerId);}catch(err){}});
 w.addEventListener('pointermove',e=>{if(!pts.has(e.pointerId))return; pts.set(e.pointerId,{x:e.clientX,y:e.clientY});
  if(pts.size===2){const a=[...pts.values()]; const d=Math.hypot(a[0].x-a[1].x,a[0].y-a[1].y);
   if(pinch0){const ns=Math.min(2.5,Math.max(fitScale(),pinchScale0*d/pinch0));
    const m=wrapPoint(pinchMid.x,pinchMid.y);
    tx=m.x-(m.x-tx)*(ns/scale); ty=m.y-(m.y-ty)*(ns/scale); scale=ns; followMode=false; userTookControl=true; applyTransform();}
   return;}
  if(drag){userTookControl=true; followMode=false; tx=drag.tx+(e.clientX-drag.x); ty=drag.ty+(e.clientY-drag.y); applyTransform();}});
 const end=e=>{pts.delete(e.pointerId); if(pts.size<2)pinch0=0; if(pts.size===0)drag=null;};
 w.addEventListener('pointerup',end); w.addEventListener('pointercancel',end);
 w.addEventListener('wheel',e=>{e.preventDefault(); userTookControl=true; followMode=false;
  const ns=Math.min(2.5,Math.max(fitScale(),scale*(e.deltaY<0?1.1:0.9)));
  const m=wrapPoint(e.clientX,e.clientY); tx=m.x-(m.x-tx)*(ns/scale); ty=m.y-(m.y-ty)*(ns/scale); scale=ns; applyTransform();},{passive:false});
 document.getElementById('zoomIn').onclick=()=>{scale=Math.min(2.5,scale*1.25); applyTransform();};
 document.getElementById('zoomOut').onclick=()=>{scale=Math.max(fitScale(),scale/1.25); applyTransform();};
 document.getElementById('zoomPct').onclick=()=>{scale=1; centerOnHero();};
 document.getElementById('resetView').onclick=()=>{fitMap();};
})();
function updateMapLabel(){const el=document.getElementById('mapPlaceLabel'); if(!el)return;
 const stops=mapStops(); el.textContent=stops.length?(walkIdx>=0&&stops[walkIdx]?('📍 '+stops[walkIdx].spot.name+' — '+stops[walkIdx].ev.title):stops.length+' lugar(es) no mapa hoje'):'Nenhum evento hoje no mapa';}
function stepStop(dir){const stops=mapStops(); if(!stops.length)return;
 walkIdx=(walkIdx+dir+stops.length)%stops.length; const s=stops[walkIdx];
 moveHeroTo(s.x,s.y,true); updateMapLabel(); /* anda sem abrir card */}
document.getElementById('prevStopBtn').onclick=()=>stepStop(-1);
document.getElementById('nextStopBtn').onclick=()=>stepStop(1);
/* ---------- modal / ponto / interior ---------- */
function openModal(html){document.getElementById('modalCard').innerHTML=html; document.getElementById('modal').classList.add('open');}
document.getElementById('modal').onclick=e=>{if(e.target.id==='modal')e.target.classList.remove('open')};
function closeModal(){document.getElementById('modal').classList.remove('open')}
function openLand(name){const g=GUARDIANS.find(x=>x.land===name); const biome=BIOME_BY_LAND[name];
 openModal(`<h3>${esc(name)}</h3>${biome?`<img class="landBiome" src="assets/${biome}" alt="">`:''}<p>${g?`Guardião: <b>${esc(g.name)}</b> — HP ${g.hp}`:'Terra do reino do Trickster.'}</p><p class="muted">Os Contrários racharam o Coração do Reino e o Trickster viaja sozinho para juntar os pedaços. Você comanda: cada botão é uma ordem.</p><button onclick="closeModal()">Voltar ao mapa</button>`);}
/* O card do ponto SÓ aparece ao clicar no ponto — nunca ao chegar andando, nunca ao abrir o mapa. */
function openPointCard(ev,place){
 const k=kindOf(ev); const enemy=enemyFor(ev); const dmg=damageOfEvent(ev);
 openModal(`<h3>${place.icon} ${esc(place.place)}</h3>
 <p class="muted">${esc(ev.title)} · ${esc(ev.start)}–${esc(ev.end)} · ${esc(ev.area)} · ${esc(place.skill)}</p>
 ${k==='recovery'?'<p>🌿 Recuperação de energia — concluir devolve +20 HP e +10 Mana. Sem inimigo, sem batalha.</p>':`<p>⚔️ Inimigo: <b>${esc(enemy)}</b> ${enemyEmoji(enemy)} · dano das tarefas: ${dmg}</p>`}
 <div class="row">
  ${PLACE_INTERIORS[place.place]?`<button onclick="openInterior('${ev.id}')">🚪 Entrar</button>`:''}
  <button class="ghost" onclick="playEvent('${ev.id}');closeModal()">▶ Play</button>
  <button class="ghost" onclick="finishEvent('${ev.id}')">✓ Concluir +20 XP</button>
  <button class="ghost" onclick="closeModal()">Voltar ao mapa</button>
 </div>
 <h4>Tarefas</h4>${tasksBlockHTML('ev:'+ev.id,ev.tasks||[])}`);}
function openInterior(evId){const ev=S.events.find(e=>e.id===evId); if(!ev)return; const p=placeFor(ev);
 const interior=PLACE_INTERIORS[p.place];
 openModal(`<h3>${p.icon} Dentro de ${esc(p.place)}</h3>
 ${interior?`<div class="interiorImg"><img src="assets/${interior}" alt="Interior de ${esc(p.place)}"><img class="interiorHero" src="assets/trickster-iso.webp" alt="Trickster"></div>`:`<div class="interior"><span class="big">🧙</span><p><b>Trickster, O Sábio</b> está dentro de ${esc(p.place)}.</p></div>`}
 <p class="muted">${esc(ev.title)} · ${esc(ev.start)}–${esc(ev.end)}</p>
 <div class="row" style="margin-top:10px"><button onclick="openPointCardById('${ev.id}')">⬅ Voltar ao card</button><button class="ghost" onclick="closeModal()">Voltar ao mapa</button></div>`);}
function openPointCardById(evId){const ev=S.events.find(e=>e.id===evId); if(ev)openPointCard(ev,placeFor(ev));}
window.closeModal=closeModal; window.playEvent=playEvent; window.finishEvent=finishEvent;
window.toggleTaskDone=toggleTaskDone; window.toggleTaskRun=toggleTaskRun; window.editTaskTime=editTaskTime;
window.addTaskFromInput=addTaskFromInput; window.openInterior=openInterior; window.openPointCardById=openPointCardById;
window.cancelEvent=cancelEvent; window.deleteEvent=deleteEvent;

/* ---------- render geral ---------- */
function renderAll(){
 document.getElementById('todayLabel').textContent=new Date().toLocaleDateString('pt-BR',{weekday:'long',day:'numeric',month:'long'});
 document.getElementById('xpPill').textContent=S.xp+' XP'; document.getElementById('levelPill').textContent='Nv '+level();
 const hp=document.getElementById('hpText'); if(hp){hp.textContent=S.hp+'/100'; document.getElementById('hpBar').style.width=S.hp+'%';
  document.getElementById('manaText').textContent=S.mana+'/100'; document.getElementById('manaBar').style.width=S.mana+'%';
  document.getElementById('streakText').textContent='🔥 Sequência: '+S.streak+' dia(s) · Poder '+power()+' · Nível '+level();}
 const sel=document.getElementById('evArea'); if(sel)sel.innerHTML=S.areas.map(a=>`<option>${esc(a.name)}</option>`).join('');
 renderCards(); renderMap(); renderCalList();
 const gold=S.finance.reduce((s,f)=>s+(f.type==='in'?f.value:-f.value),0);
 document.getElementById('goldText').textContent='R$ '+gold.toFixed(2);
 document.getElementById('finList').innerHTML=S.finance.slice().reverse().map(f=>`<div class="card"><b>${esc(f.desc)}</b> — ${f.type==='in'?'+':'−'} R$ ${f.value.toFixed(2)} · ${esc(f.cat)}</div>`).join('');
 document.getElementById('chatBox').innerHTML=S.chat.map(m=>`<div class="msg ${m.who}">${esc(m.text)}</div>`).join('');
 renderMemory(); updateAiMode(); tickLive();}
/* ---------- Calendário (criar/editar eventos) ---------- */
function renderCalList(){
 const box=document.getElementById('calList'); if(!box)return;
 const evs=todayEvents();
 box.innerHTML='<div class="card"><h3>📅 Eventos de hoje</h3>'+(evs.map(e=>`<div class="calItem"><span><b>${esc(e.title)}</b><br><span class="muted">${esc(e.start)}–${esc(e.end)} · ${esc(e.area)}${e.done?' · ✅ feito':''}${e.cancelled?' · ✕ cancelado':''}</span></span><button class="ghost" onclick="editEvent('${e.id}')">Editar</button><button class="ghost danger" onclick="deleteEvent('${e.id}')">Apagar</button></div>`).join('')||'<p class="muted">Nenhum evento hoje.</p>')+'</div>';}
function editEvent(id){const ev=S.events.find(e=>e.id===id); if(!ev)return;
 openModal(`<h3>Editar evento</h3>
 <label>Título</label><input id="edTitle" value="${esc(ev.title)}">
 <div class="row"><div style="flex:1"><label>Início</label><input id="edStart" type="time" value="${esc(ev.start)}"></div><div style="flex:1"><label>Fim</label><input id="edEnd" type="time" value="${esc(ev.end)}"></div></div>
 <label>Área</label><select id="edArea">${S.areas.map(a=>`<option ${a.name===ev.area?'selected':''}>${esc(a.name)}</option>`).join('')}</select>
 <div class="row"><button onclick="saveEditEvent('${ev.id}')">Salvar</button><button class="ghost" onclick="cancelEvent('${ev.id}');closeModal()">${ev.cancelled?'↩ Restaurar':'✕ Cancelar evento'}</button><button class="ghost" onclick="closeModal()">Fechar</button></div>`);}
function saveEditEvent(id){const ev=S.events.find(e=>e.id===id); if(!ev)return;
 ev.title=document.getElementById('edTitle').value.trim()||ev.title;
 ev.start=document.getElementById('edStart').value||ev.start; ev.end=document.getElementById('edEnd').value||ev.end;
 ev.area=document.getElementById('edArea').value||ev.area; save(); closeModal(); renderAll();}
window.editEvent=editEvent; window.saveEditEvent=saveEditEvent;
document.getElementById('addEventBtn').onclick=()=>{const t=document.getElementById('evTitle').value.trim(); if(!t)return alert('Dê um título ao evento.');
 S.events.push({id:uid(),date:todayStr(),title:t,start:document.getElementById('evStart').value,end:document.getElementById('evEnd').value,area:document.getElementById('evArea').value||areaOf(t),tasks:[],done:false,cancelled:false,played:false}); save(); renderAll(); document.getElementById('evTitle').value='';};
document.getElementById('addFinBtn').onclick=()=>{const v=parseFloat(document.getElementById('finVal').value); if(!v)return; S.finance.push({desc:document.getElementById('finDesc').value||'Lançamento',value:v,type:document.getElementById('finType').value,cat:document.getElementById('finCat').value||'Geral'}); S.xp+=10; save(); renderAll();};
/* ---------- vista Cards / Mapa (persistida) ---------- */
function setView(v){
 localStorage.setItem(VIEW_KEY,v);
 document.getElementById('viewCardsBtn').classList.toggle('active',v==='cards');
 document.getElementById('viewMapBtn').classList.toggle('active',v==='mapa');
 document.getElementById('cardsView').hidden=v!=='cards';
 document.getElementById('mapView').hidden=v!=='mapa';
 if(v==='mapa'){renderMap(); fitMap(); walkIdx=-1; updateMapLabel();}
 else focusNowCard();}
document.getElementById('viewCardsBtn').onclick=()=>setView('cards');
document.getElementById('viewMapBtn').onclick=()=>setView('mapa');
document.getElementById('dailyBtn').onclick=()=>{const l=document.getElementById('dailyList'); l.hidden=!l.hidden; renderDailyButton();};
/* ---------- abas ---------- */
document.querySelectorAll('nav button[data-tab]').forEach(b=>b.onclick=()=>{document.querySelectorAll('nav button[data-tab]').forEach(x=>x.classList.remove('active')); b.classList.add('active'); document.querySelectorAll('.tab').forEach(t=>t.classList.remove('active')); document.getElementById('tab-'+b.dataset.tab).classList.add('active'); if(b.dataset.tab==='cards')focusNowCard();});
/* ---------- Ficha do Personagem (avatar) e Configurações (engrenagem) ---------- */
function openSheet(){
 const gold=S.finance.reduce((s,f)=>s+(f.type==='in'?f.value:-f.value),0);
 const boss=GUARDIANS[GUARDIANS.length-1];
 openModal(`<h3>🧙 Ficha do Personagem</h3>
 <div class="sheetArt"><img src="assets/avatar-trickster.webp" alt="Trickster, O Sábio"></div>
 <p style="text-align:center"><b>Trickster, O Sábio</b><br><span class="muted">Jovem sábio de óculos redondos, manto verde com runas e cajado de madeira.</span></p>
 <div class="sheetGrid">
  <div class="cell">Nível<b>${level()}</b></div><div class="cell">Poder<b>${power()}</b></div>
  <div class="cell">Sequência<b>${S.streak} dia(s)</b></div><div class="cell">Ouro<b>R$ ${gold.toFixed(2)}</b></div>
 </div>
 <p><b>❤️ HP ${S.hp}/100</b></p><div class="bar hp"><i style="width:${S.hp}%"></i></div>
 <p><b>🔮 Mana ${S.mana}/100</b></p><div class="bar mana"><i style="width:${S.mana}%"></i></div>
 <p><b>👹 Chefe da semana:</b> ${boss.name} — HP ${boss.hp} · Revisão de sábado às 19h, +100 XP</p>
 <p><b>📖 História:</b> Os Contrários racharam o Coração do Reino e o Trickster viaja sozinho para juntar os pedaços. Você é o comandante: cada ação real é um comando de jogo.</p>
 <button onclick="closeModal()">Fechar</button>`);}
function openSettings(){
 openModal(`<h3>⚙️ Configurações</h3>
 <label><input type="checkbox" id="darkToggle" ${S.settings.dark?'checked':''} style="width:auto"> Modo escuro</label>
 <p class="muted">No mapa, as palavras continuam em tinta escura sobre pergaminho claro, para ficarem legíveis nos dois modos.</p>
 <p class="muted">Vista principal: <b>${localStorage.getItem(VIEW_KEY)==='mapa'?'Mapa':'Cards'}</b> (troque no seletor Cards/Mapa no topo da aba principal; a escolha fica salva neste aparelho).</p>
 <p class="muted">Dados salvos só neste aparelho. Nada é enviado para nenhum servidor, exceto a agenda do Google (se conectado) e a IA online (se você colocar uma chave).</p>
 <div class="row"><button onclick="closeModal()">Fechar</button></div>`);
 document.getElementById('darkToggle').onchange=e=>{S.settings.dark=e.target.checked; applyTheme(); save();};}
function applyTheme(){document.body.classList.toggle('dark',!!S.settings.dark);}
document.getElementById('avatarBtn').onclick=openSheet;
document.getElementById('settingsBtn').onclick=openSettings;
/* ---------- timers ao vivo (sem re-render: não reiniciam ao abrir/fechar cards) ---------- */
function tickLive(){
 const now=new Date();
 document.querySelectorAll('[data-ev-timer]').forEach(el=>{const ev=S.events.find(e=>e.id===el.dataset.evTimer); if(!ev)return;
  const s=toDate(ev.start), e=toDate(ev.end);
  if(ev.done){el.textContent='✅ Concluído';}
  else if(ev.cancelled){el.textContent='✕ Cancelado';}
  else if(now<s){const diff=Math.max(0,s-now); const h=Math.floor(diff/36e5),m=Math.floor(diff%36e5/6e4),ss=Math.floor(diff%6e4/1e3);
   el.textContent='⏳ Começa em '+(h>0?h+'h ':'')+String(m).padStart(2,'0')+':'+String(ss).padStart(2,'0');}
  else if(now<e){const diff=now-s; const m=Math.floor(diff/6e4),ss=Math.floor(diff%6e4/1e3);
   el.textContent='▶ Decorrido '+String(m).padStart(2,'0')+':'+String(ss).padStart(2,'0');}
  else {el.textContent='⏰ Encerrado às '+ev.end+' — ainda dá para concluir';}});
 document.querySelectorAll('[data-ev-prog]').forEach(el=>{const ev=S.events.find(e=>e.id===el.dataset.evProg); if(!ev)return;
  const s=toDate(ev.start), e=toDate(ev.end); const total=e-s; if(total<=0)return;
  const pct=Math.min(100,Math.max(0,(Date.now()-s)/total*100));
  el.style.width=(ev.done?100:pct)+'%'; el.classList.toggle('late',Date.now()>e&&!ev.done);});
 document.querySelectorAll('[data-task-time]').forEach(el=>{const key=el.dataset.taskTime; const sep=key.lastIndexOf('|');
  const loc=key.slice(0,sep), tid=key.slice(sep+1); const f=findTask(loc); if(!f)return;
  const t=f.list.find(x=>x.id===tid); if(t)el.textContent=fmtTask(taskSeconds(t));});
 updateDamageLabels();}
setInterval(tickLive,1000);
/* ---------- Muse: chat local + IA online ---------- */
function aiReply(q){const t=q.toLowerCase(); const m=t.match(/lan[cç]ar gasto (\d+(?:[.,]\d+)?)\s*(.*)/);
 if(m){const v=parseFloat(m[1].replace(',','.')); S.finance.push({desc:'Gasto via Muse',value:v,type:'out',cat:(m[2]||'Geral').trim()||'Geral'}); S.xp+=10; save(); renderAll(); return `Lancei a saída de R$ ${v.toFixed(2)} (${(m[2]||'Geral').trim()}). +10 XP.`;}
 const em=t.match(/criar evento (.+?) (\d{1,2}:\d{2}) (\d{1,2}:\d{2})/);
 if(em){S.events.push({id:uid(),date:todayStr(),title:em[1].trim(),start:em[2],end:em[3],area:areaOf(em[1]),tasks:[],done:false,cancelled:false,played:false}); save(); renderAll(); return `Criei o evento “${em[1].trim()}” hoje, ${em[2]}–${em[3]}.`;}
 if(/sono|dormi/.test(t))return 'Obrigado pelo relato do sono. Anotei: sono é recuperação de energia (+20 HP / +10 Mana quando concluído). Como você acordou hoje, de 1 a 5?';
 if(/destino/.test(t))return 'Seu destino é: '+S.destino;
 return 'Entendi. Posso lançar gastos, criar eventos e te lembrar das missões de hoje: '+dailyMissions().map(x=>x.area).join(', ')+'. O que você quer comandar agora?';}
function aiHasKey(){return !!(S.ai&&S.ai.apiKey)}
function aiMode(){return (aiHasKey()&&navigator.onLine)?'online':'local'}
function updateAiMode(){
 const pill=document.getElementById('aiModePill'); if(!pill)return;
 if(aiMode()==='online'){pill.textContent='IA online · '+(S.ai.model||S.ai.provider);}
 else{pill.textContent=aiHasKey()?'Muse local (offline — sem internet agora)':'Muse local (offline — sem chave de IA)';}
 const st=document.getElementById('aiStatus'); if(st)st.textContent=aiHasKey()?('Chave salva neste aparelho · provedor '+S.ai.provider+' · modelo '+(S.ai.model||'(padrão)')+'. Para trocar, cole a nova chave e salve.'):'Nenhuma chave salva. Sem chave, a Muse responde com a assistente local.';}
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
Memórias que o usuário pediu para lembrar: ${S.memories.join('; ')||'nenhuma'}.
Se ele pedir para lançar gasto ou criar evento, responda confirmando e diga o que seria lançado/criado; o app executa esses comandos simples localmente quando escritos como "lançar gasto 37 mercado" ou "criar evento Inglês 14:00 15:00".`;}
async function callOnlineAI(q){
 const ctx=buildAIContext();
 if(S.ai.provider==='anthropic'){
  const r=await fetch('https://api.anthropic.com/v1/messages',{method:'POST',headers:{'Content-Type':'application/json','x-api-key':S.ai.apiKey,'anthropic-version':'2023-06-01','anthropic-dangerous-direct-browser-access':'true'},body:JSON.stringify({model:S.ai.model||'claude-sonnet-4-20250514',max_tokens:600,system:ctx,messages:[{role:'user',content:q}]})});
  if(!r.ok)throw new Error('Anthropic '+r.status); const j=await r.json();
  return (j.content||[]).map(b=>b.text||'').join('');}
 if(S.ai.provider==='gemini'){
  const model=S.ai.model||'gemini-3.8-flash';
  const r=await fetch(`https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent?key=${encodeURIComponent(S.ai.apiKey)}`,{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({system_instruction:{parts:[{text:ctx}]},contents:[{parts:[{text:q}]}]})});
  if(!r.ok)throw new Error('Gemini '+r.status); const j=await r.json();
  return (((j.candidates||[])[0]||{}).content||{parts:[]}).parts.map(p=>p.text||'').join('');}
 const base=(S.ai.endpoint||'https://api.openai.com/v1').replace(/\/$/,'');
 const r=await fetch(base+'/chat/completions',{method:'POST',headers:{'Content-Type':'application/json','Authorization':'Bearer '+S.ai.apiKey},body:JSON.stringify({model:S.ai.model||'gpt-4o-mini',messages:[{role:'system',content:ctx},{role:'user',content:q}],temperature:0.7})});
 if(!r.ok)throw new Error('API '+r.status); const j=await r.json();
 return (j.choices&&j.choices[0]&&j.choices[0].message&&j.choices[0].message.content)||'';}
async function sendChatMessage(){
 const inp=document.getElementById('chatInput'); const q=inp.value.trim(); if(!q)return;
 S.chat.push({who:'me',text:q}); inp.value=''; save(); renderAll();
 if(aiMode()==='online'){
  try{
   const reply=await callOnlineAI(q);
   if(!reply.trim())throw new Error('resposta vazia');
   S.chat.push({who:'ai',text:reply}); save(); renderAll(); return;
  }catch(err){
   S.chat.push({who:'sys',text:'Não consegui falar com a IA online agora ('+(err.message||'erro')+'). Respondi com a assistente local — tente de novo quando voltar a internet.'});}
 }else{
  S.chat.push({who:'sys',text:aiHasKey()?'Sem internet agora — respondi com a assistente local. Os dados continuam salvos no aparelho.':'Sem chave de IA configurada — respondi com a assistente local (offline). Para usar IA online, coloque a chave em ⚙️ IA online abaixo.'});}
 S.chat.push({who:'ai',text:aiReply(q)}); save(); renderAll();}
document.getElementById('sendChat').onclick=sendChatMessage;
document.getElementById('chatInput').addEventListener('keydown',e=>{if(e.key==='Enter')sendChatMessage()});
document.getElementById('clearChatBtn').onclick=()=>{S.chat=[{who:'ai',text:'Oi! Sou a Muse do Flow. O que vamos comandar hoje?'}]; save(); renderAll();};
document.getElementById('micBtn').onclick=()=>{
 const SR=window.SpeechRecognition||window.webkitSpeechRecognition;
 if(!SR){alert('Reconhecimento de voz não disponível neste aparelho/navegador. Digite sua mensagem.'); return;}
 if(!navigator.onLine){alert('O microfone precisa de internet para reconhecer a voz. Digite sua mensagem — o resto funciona offline.'); return;}
 const rec=new SR(); rec.lang='pt-BR'; rec.interimResults=false; rec.maxAlternatives=1;
 rec.onresult=e=>{document.getElementById('chatInput').value=e.results[0][0].transcript; sendChatMessage();};
 rec.onerror=()=>alert('Não entendi o áudio. Tente de novo ou digite.');
 rec.start();};
document.getElementById('speakBtn').onclick=()=>{
 if(!('speechSynthesis' in window)){alert('Leitura em voz alta não disponível neste aparelho.'); return;}
 const last=[...S.chat].reverse().find(m=>m.who==='ai'); if(!last)return;
 const u=new SpeechSynthesisUtterance(last.text); u.lang='pt-BR'; speechSynthesis.cancel(); speechSynthesis.speak(u);};
document.querySelectorAll('#energyRow button').forEach(b=>b.onclick=()=>{
 const note=prompt('Quer anotar algo sobre como está se sentindo? (opcional)')||'';
 S.checkins.push({date:todayStr(),time:new Date().toTimeString().slice(0,5),energy:Number(b.dataset.energy),note});
 if(S.checkins.length>60)S.checkins=S.checkins.slice(-60);
 save(); renderAll();});
function renderMemory(){
 const box=document.getElementById('memoryBox'); if(!box)return;
 const facts=[
  `Destino: ${S.destino}`,
  `Nível ${level()} · ${S.xp} XP · sequência de ${S.streak} dia(s) · HP ${S.hp}/100 · Mana ${S.mana}/100`,
  `Áreas: ${S.areas.map(a=>`${a.name} (${a.xp} XP)`).join(', ')}`,
  `Energia: ${S.checkins.length?('último check-in '+S.checkins[S.checkins.length-1].energy+'/5 em '+S.checkins[S.checkins.length-1].date):'nenhum check-in ainda'}`,
  `Missões de hoje: ${dailyMissions().map(m=>m.area+(m.done?' ✅':'')).join(', ')}`];
 box.innerHTML=facts.map(f=>`<div class="memItem"><span>📌 ${f}</span></div>`).join('')
  +S.memories.map((m,i)=>`<div class="memItem"><span>💭 ${esc(m)}</span><button class="ghost" onclick="forgetMemory(${i})">✕ esquecer</button></div>`).join('');
 const last=S.checkins[S.checkins.length-1];
 const el=document.getElementById('energyLast'); if(el)el.textContent=last?`Último check-in: energia ${last.energy}/5 em ${last.date} às ${last.time||''}${last.note?' — '+last.note:''}`:'Nenhum check-in ainda. Toque num número acima para registrar como está sua energia.';}
function forgetMemory(i){S.memories.splice(i,1); save(); renderAll();}
window.forgetMemory=forgetMemory;
document.getElementById('addMemoryBtn').onclick=()=>{
 const v=document.getElementById('newMemory').value.trim(); if(!v)return;
 S.memories.push(v); document.getElementById('newMemory').value=''; save(); renderAll();};
document.getElementById('saveAiBtn').onclick=()=>{
 S.ai={provider:document.getElementById('aiProvider').value,model:document.getElementById('aiModel').value.trim()||'gemini-3.8-flash',endpoint:document.getElementById('aiEndpoint').value.trim(),apiKey:document.getElementById('aiKey').value.trim()};
 save(); updateAiMode(); alert(S.ai.apiKey?'Chave salva só neste aparelho. A Muse passa a usar a IA online quando houver internet.':'Chave vazia — nada salvo. A Muse continua local.');};
document.getElementById('clearAiBtn').onclick=()=>{
 S.ai.apiKey=''; document.getElementById('aiKey').value=''; save(); updateAiMode(); alert('Chave apagada deste aparelho. A Muse voltou a ser só local.');};
(function fillAiForm(){document.getElementById('aiProvider').value=S.ai.provider||'gemini'; document.getElementById('aiModel').value=S.ai.model||''; document.getElementById('aiEndpoint').value=S.ai.endpoint||'';})();

/* ---------- Google Agenda (opcional, só no APK configurado) ---------- */
const GOOGLE_CLIENT_PLACEHOLDER='YOUR_GOOGLE_OAUTH_CLIENT_ID.apps.googleusercontent.com';
const GOOGLE_CLIENT_ID='YOUR_GOOGLE_OAUTH_CLIENT_ID.apps.googleusercontent.com';
function googlePlugin(){try{return (window.Capacitor&&window.Capacitor.Plugins&&window.Capacitor.Plugins.GoogleAuth)||null}catch(e){return null}}
function googleConfigured(){return !!(GOOGLE_CLIENT_ID&&GOOGLE_CLIENT_ID!==GOOGLE_CLIENT_PLACEHOLDER)}
function renderGoogleStatus(){
 const st=document.getElementById('googleStatus'); if(!st)return;
 st.textContent=S.google.connected?`Conectado como ${S.google.name||S.google.email} (${S.google.email}). Eventos da agenda aparecem nos cards e no mapa, e ficam salvos offline.`:'Não conectado. Sem login, o Flow funciona só com os eventos que você criar aqui — tudo salvo no aparelho, offline.';
 document.getElementById('googleLastSync').textContent=S.google.lastSync?('Última sincronização: '+new Date(S.google.lastSync).toLocaleString('pt-BR')):'Nunca sincronizado.';
 document.getElementById('googleSyncBtn').disabled=!S.google.connected;}
function gcalToEvent(it){
 const s=it.start&&(it.start.dateTime||it.start.date); const e=it.end&&(it.end.dateTime||it.end.date);
 if(!s)return null; const d=new Date(s); if(isNaN(d))return null;
 return {id:'gcal-'+it.id,gcalId:it.id,source:'google',date:d.toISOString().slice(0,10),title:it.summary||'(sem título)',
  start:s.length>10?s.slice(11,16):'09:00',end:e?(e.length>10?e.slice(11,16):'10:00'):'10:00',
  area:areaOf(it.summary||''),tasks:[],done:false,cancelled:false,played:false};}
async function fetchCalendarEvents(accessToken){
 const now=new Date(); const max=new Date(now.getTime()+30*24*3600*1000);
 const url='https://www.googleapis.com/calendar/v3/calendars/primary/events?singleEvents=true&orderBy=startTime&maxResults=250&timeMin='+encodeURIComponent(now.toISOString())+'&timeMax='+encodeURIComponent(max.toISOString());
 const r=await fetch(url,{headers:{Authorization:'Bearer '+accessToken}});
 if(!r.ok)throw new Error('Google Agenda respondeu '+r.status);
 const j=await r.json();
 return (j.items||[]).map(gcalToEvent).filter(Boolean);}
async function syncCalendar(silent){
 if(!S.google.connected){if(!silent)alert('Entre com o Google primeiro na aba Conta.'); return 0;}
 if(!navigator.onLine){if(!silent)alert('Sem internet agora. Os eventos da agenda já salvos continuam aparecendo offline.'); return -1;}
 const G=googlePlugin(); if(!G){if(!silent)alert('Login com Google disponível só no APK, depois de configurar o Client ID (veja GOOGLE_SETUP.md).'); return 0;}
 try{
  const auth=await G.refresh();
  const evs=await fetchCalendarEvents(auth.accessToken);
  const kept=S.events.filter(e=>e.source!=='google');
  /* preserva tarefas locais de eventos da agenda com o mesmo gcalId */
  evs.forEach(e=>{const old=S.events.find(x=>x.gcalId===e.gcalId); if(old){e.tasks=old.tasks||[]; e.done=old.done; e.played=old.played; e.cancelled=old.cancelled;}});
  S.events=kept.concat(evs);
  S.google.lastSync=new Date().toISOString(); save(); renderAll(); renderGoogleStatus();
  if(!silent)alert(`Agenda sincronizada: ${evs.length} evento(s) dos próximos 30 dias nos cards e no mapa.`);
  return evs.length;
 }catch(err){ if(!silent)alert('Não consegui sincronizar agora. Os eventos já salvos continuam offline.'); return -1; }}
async function googleSignIn(){
 if(!navigator.onLine){alert('Sem internet agora — o login com Google precisa de internet uma vez. O resto do Flow continua offline.'); return;}
 const G=googlePlugin();
 if(!G){alert('Login com Google disponível só no APK. No navegador, crie os eventos manualmente — eles ficam salvos offline.'); return;}
 if(!googleConfigured()){alert('Falta configurar o Client ID do Google (GOOGLE_SETUP.md). O desenvolvedor precisa criar o OAuth Client ID no Google Cloud e rebuildar o APK. Enquanto isso, o Flow continua normal, offline, com eventos manuais.'); return;}
 try{
  const u=await G.signIn();
  S.google={connected:true,email:u.email||'',name:u.name||'',lastSync:S.google.lastSync}; save(); renderGoogleStatus();
  await syncCalendar(true);
 }catch(err){alert('Login cancelado ou falhou. Nada mudou — o Flow continua offline com seus eventos manuais.');}}
async function googleSignOut(){
 const G=googlePlugin(); try{if(G)await G.signOut();}catch(e){}
 S.google={connected:false,email:'',name:'',lastSync:S.google.lastSync}; save(); renderGoogleStatus();}
document.getElementById('googleSignInBtn').onclick=googleSignIn;
document.getElementById('googleSignOutBtn').onclick=googleSignOut;
document.getElementById('googleSyncBtn').onclick=()=>syncCalendar(false);
/* ---------- offline / install / SW ---------- */
function updateOfflineBar(){
 const bar=document.getElementById('offlineBar'); if(bar)bar.hidden=navigator.onLine;
 const sync=document.getElementById('googleSyncBtn'); if(sync&&S.google.connected)sync.disabled=!navigator.onLine;}
window.addEventListener('online',()=>{updateOfflineBar(); if(S.google.connected)syncCalendar(true);});
window.addEventListener('offline',updateOfflineBar);
let deferred=null;
window.addEventListener('beforeinstallprompt',e=>{e.preventDefault(); deferred=e; document.getElementById('installBar').hidden=false;});
document.getElementById('installBtn').onclick=async()=>{if(deferred){deferred.prompt(); await deferred.userChoice; deferred=null; document.getElementById('installBar').hidden=true;}};
if('serviceWorker' in navigator){window.addEventListener('load',()=>{navigator.serviceWorker.register('./sw.js').then(r=>{r.addEventListener('updatefound',()=>{document.getElementById('updateBar').hidden=false;});}).catch(()=>{});});}
/* ---------- init ---------- */
applyTheme();
renderAll();
renderGoogleStatus();
updateOfflineBar();
setView(localStorage.getItem(VIEW_KEY)==='mapa'?'mapa':'cards');
if(S.google.connected&&navigator.onLine)syncCalendar(true);
