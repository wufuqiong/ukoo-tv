// Offline fixture for the exact locally shipped JavaScript strings; no network or real account.
const fs=require('fs'),path=require('path'),assert=require('assert');
const src=fs.readFileSync(path.join(__dirname,'../android/x5/ukoo/src/main/java/com/ukoo/tv/PublicLinks.java'),'utf8');
const literals=s=>[...s.matchAll(/"(?:\\.|[^"\\])*"/g)].map(m=>JSON.parse(m[0])).join("");
const section=(a,b)=>src.slice(src.indexOf(a),src.indexOf(b,src.indexOf(a)+1));
const common=literals(section("String COMMON=","String CARDS="));
const cards=common+literals(section("String CARDS=","String SEARCH="));
const raw=section("String BROWSE=","String EPISODES="),marker=raw.indexOf("+CARDS");
const script=literals(raw.slice(0,marker))+cards+literals(raw.slice(marker+6));
let n=0;function check(value,label){assert.ok(value,label);n++;}
const home={protocol:"https:",hostname:"www.youku.com",pathname:"/",port:""};
function link({url="https://v.youku.com/v_show/id_X1.html",title="",text="",image=null,visible=true,search=""}={}){
    return {href:url,search,textContent:text,getAttribute:k=>k==="title"?title:null,querySelector:()=>image,getBoundingClientRect:()=>({width:visible?200:0,height:100})};
}
function img(alt,src){return {getAttribute:k=>k==="alt"?alt:null,currentSrc:src}}
function run(links,body="",location=home){
    return JSON.parse(new Function("document","location","getComputedStyle","return "+script)({body:{innerText:body},querySelectorAll:()=>links},location,()=>({visibility:"visible",display:"block"})));
}
check(run([link({title:"示例",image:img("海报","https://img.alicdn.com/a.jpg?token=secret"),url:"https://v.youku.com/v_show/id_X1.html?token=secret&s=series",search:"?token=secret&s=series"})])[0].videoLink==="https://v.youku.com/v_show/id_X1.html?s=series","query canonical");
check(run([link({title:"示例",image:img("海报","https://img.alicdn.com/a.jpg?token=secret")})])[0].img==="https://img.alicdn.com/a.jpg","image stripped");
check(run([link({text:"  影视   名称  "})])[0].title==="影视 名称","text-only");
check(run([link({text:"播放"})]).length===0,"generic label");
check(run([link({title:"示例",visible:false})]).length===0,"hidden");
check(run([link({title:"示例",url:"https://v.youku.com.evil.example/v_show/id_X1.html"})]).length===0,"foreign");
check(run([link({title:"示例"}),link({title:"重复"})]).length===1,"duplicate");
check(run([link({title:"示例"})],"请验证后继续").length===0,"challenge");
check(run([link({title:"示例"})],"",{...home,pathname:"/ku/usc/index/"}).length===0,"account");
check(run([link({title:"示例"})],"",{...home,protocol:"http:"}).length===0,"non TLS");
check(run([link({title:"示例"})],"",{...home,hostname:"so.youku.com",pathname:"/search_video/q_test"}).length===1,"public search");
check(run(Array.from({length:70},(_,i)=>link({title:"示例"+i,url:"https://v.youku.com/v_show/id_X"+i+".html"}))).length===60,"bounded");
check(run([link({title:"示例"})],"",{...home,pathname:"/ku/webhome"}).length===1,"official home redirect");
check(run([link({title:"示例"})],"",{...home,pathname:"/ku/webmovie"}).length===1,"official movie redirect");
check(run([link({title:"示例"})],"",{...home,hostname:"movie.youku.com"}).length===1,"official movie landing");
check(run([link({title:"示例"})],"",{...home,hostname:"movie.youku.com",pathname:"/account"}).length===0,"unrelated movie subdomain path");
check(run([link({title:"示例"})],"",{...home,pathname:"/ku/webmovie-account"}).length===0,"unrelated web path");
console.log("PASS: "+n+" public link fixture assertions");
