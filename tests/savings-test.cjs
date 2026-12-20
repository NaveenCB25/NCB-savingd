// Test the bundled application's real JavaScript using a small DOM stub.
const fs=require('node:fs'),path=require('node:path'),vm=require('node:vm'),assert=require('node:assert/strict');
const html=fs.readFileSync(path.join(__dirname,'../app/src/main/assets/index.html'),'utf8');
const source=html.match(/<script>([\s\S]*?)<\/script>/)[1];
function element(){return {textContent:'',value:'',style:{},dataset:{},children:[],parentElement:{setAttribute(){}},classList:{add(){},remove(){},toggle(){}},setAttribute(){},addEventListener(){},append(x){this.children.push(x)},remove(){},set innerHTML(x){this.children=[];this._innerHTML=x},get innerHTML(){return this._innerHTML}}}
let elements=new Map(),store=new Map();
const document={getElementById(id){if(!elements.has(id))elements.set(id,element());return elements.get(id)},querySelectorAll(){return []},createElement(){return element()},body:element()};
const sandbox={document,window:{matchMedia(){return {matches:true}},addEventListener(){},scrollTo(){}},localStorage:{getItem(k){return store.get(k)||null},setItem(k,v){store.set(k,v)}},setTimeout(){return 0},clearTimeout(){},setInterval(){},requestAnimationFrame(){},confirm(){return true},Intl,console,Date};
sandbox.window.window=sandbox.window;
vm.createContext(sandbox);
vm.runInContext(source,sandbox);
function read(code){return vm.runInContext(code,sandbox)}
assert.equal(read('target(1)'),10);assert.equal(read('target(100)'),1000);
assert.equal(read('planned(25)'),3250);assert.equal(read('planned(50)'),12750);assert.equal(read('planned(75)'),28500);assert.equal(read('planned(100)'),50500);
assert.equal(read('dayNumber()'),1);assert.equal(read('sum().total'),0);
read('toggleDay(1);toggleDay(2)');assert.equal(read('sum().total'),30);assert.equal(read('sum().count'),2);
read('enterDemo()');assert.equal(read('sum().total'),30);
read('toggleDay(2)');assert.equal(read('sum().total'),10);
read('for(let n=2;n<=100;n++){ state.days["d"+n]=true }; persistDemo(); render()');
assert.equal(read('sum().total'),50500);assert.equal(read('sum().count'),100);
read('enterDemo()');assert.equal(read('sum().total'),50500);
read('window.ncbAccount({name:"Account A",email:"a@example.test"})');assert.equal(read('sum().total'),0);
read('window.ncbData({startDate:isoToday(),days:{d1:true}},false,false)');assert.equal(read('sum().total'),10);
read('window.ncbAccount({name:"Account B",email:"b@example.test"})');assert.equal(read('sum().total'),0);
read('window.ncbData({startDate:isoToday(),days:{d2:true}},false,false)');assert.equal(read('sum().total'),20);
read('enterDemo()');assert.equal(read('sum().total'),50500);
assert.equal(read('validDate("2026-02-30")'),false);
console.log('PASS: calculation, milestone totals, record and undo, storage reload, 100-day goal, simulated account state separation, demo isolation, date validation');
