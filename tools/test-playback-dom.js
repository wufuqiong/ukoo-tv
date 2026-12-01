// Synthetic DOM regression tests of exact checked-in Java JS expressions; no network.
const fs=require('fs'),path=require('path'),assert=require('assert');
const read=f=>fs.readFileSync(path.join(__dirname,'../android/x5/ukoo/src/main/java/com/ukoo/tv/',f),'utf8');
const geom=read('VideoGeometry.java'),controls=read('YoukuControls.java');
function expr(s,vars){return new Function(...Object.keys(vars),'return ('+s.replace(/^\s*\/\/.*$/gm,'').replace(/JSONObject\.quote\(/g,'JSON.stringify(')+');')(...Object.values(vars));}
function constant(src,name,vars={}){let key='String '+name+'=',i=src.indexOf(key);assert.ok(i>=0,name);let value=src.slice(i+key.length);return expr(value.slice(0,value.indexOf(';\n')),vars);}
function method(src,signature,vars={}){let start=src.indexOf(signature);assert.ok(start>=0,signature);let a=src.indexOf('return "',start),b=src.indexOf('return MEDIA',start),i=b>=0&&(a<0||b<a)?b:a;let value=src.slice(i+7);return expr(value.slice(0,value.indexOf(';\n')),vars);}
const SELECT=constant(geom,'SELECT'),SNAPSHOT=constant(geom,'SNAPSHOT'),MEDIA=constant(controls,'MEDIA');
const location={protocol:'https:',hostname:'www.youku.com',pathname:'/example-play',port:''};
const fit=(automatic,webWidth=1920,webHeight=952)=>method(geom,'static String fit(String host,String path,int webWidth,int webHeight,boolean automatic)',{host:location.hostname,path:location.pathname,webWidth,webHeight,automatic,SELECT,SNAPSHOT});
const restore=method(geom,'static String restore(',{host:location.hostname,path:location.pathname});
const bind=action=>method(controls,'static String bind(',{uri:{getHost:()=>location.hostname,getRawPath:()=>location.pathname},action,java:{util:{Locale:{ROOT:'en'}}}});
const play=bind(constant(controls,'PLAY',{MEDIA})),status=bind(constant(controls,'STATUS',{MEDIA})),seek=delta=>bind(method(controls,'static String seek(',{MEDIA,delta})),webFull=bind(constant(controls,'WEB_FULL',{MEDIA}));
function fixture({paused=false,count=1,challenge=false,top=88,viewport=1746,seekable=true,loc=location}={}){
    let props={},priorities={},y=top,scroll=[12,34],changes=0,clicked=0;
    const style={getPropertyValue:k=>props[k]||'',getPropertyPriority:k=>priorities[k]||'',setProperty(k,v,p){props[k]=v;priorities[k]=p;changes++},removeProperty(k){delete props[k];delete priorities[k];changes++}};
    const v={style,videoWidth:960,videoHeight:540,readyState:4,networkState:1,error:null,paused,ended:false,duration:60,currentTime:20,
        getBoundingClientRect(){let width=parseInt(props.width)||960,height=parseInt(props.height)||540;return {width,height,left:0,top:y,right:width,bottom:y+height}},
        scrollIntoView(){y=0;scroll=[12,122]},pause(){this.paused=true},play(){this.paused=false;return {catch(){}}},seekable:{length:seekable?1:0,start:()=>0,end:()=>60}};
    const body={innerText:challenge?'请验证后继续':''};v.parentElement=body;
    const btn={getAttribute:()=>null,disabled:false,getBoundingClientRect:()=>({width:20,height:20}),click(){clicked++}};
    const document={body,documentElement:{clientWidth:960,clientHeight:viewport},querySelectorAll:s=>s==='video'?Array(count).fill(v):s==='#webfullscreen-icon'?[btn]:[]};
    const window={get pageXOffset(){return scroll[0]},get pageYOffset(){return scroll[1]},scrollTo(x,y){scroll=[x,y]}};
    function run(script){return new Function('location','document','window','getComputedStyle','return '+script)(loc,document,window,e=>({visibility:'visible',display:'block',objectFit:props['object-fit']||'fill',overflowX:'visible',overflowY:'visible'}));}
    return {v,props,run,changes:()=>changes,clicked:()=>clicked,scroll:()=>scroll};
}
let n=0;function check(v,label){assert.ok(v,label);n++}
let f=fixture(),r=JSON.parse(f.run(fit(true)));
check(r.boxWidth===846&&r.boxHeight===476&&r.top===0,'Sony measured viewport');
check(f.props['object-fit']==='contain','contain');
check(f.run(restore)==='ok'&&Object.keys(f.props).length===0,'restore inline properties');
check(f.scroll()[0]===12&&f.scroll()[1]===34,'restore scroll');
f=fixture({paused:true});check(f.run(fit(true))==='{}'&&f.changes()===0,'no automatic paused fit');
check(JSON.parse(f.run(fit(false))).boxHeight===476,'explicit paused fit');
f=fixture({count:2});check(f.run(fit(true))==='{}'&&f.changes()===0,'ambiguous media');
f=fixture({challenge:true});check(JSON.parse(f.run(fit(true))).challenge===true&&f.changes()===0,'challenge stops');
f=fixture({loc:{...location,pathname:'/different'}});check(f.run(fit(true))==='{}'&&f.changes()===0,'changed path');
f=fixture({top:0});r=JSON.parse(f.run(fit(true,1920,1080)));check(r.alreadyFits===true&&f.changes()===0,'already fits no mutation');
f=fixture({viewport:400});check(JSON.parse(f.run(fit(true))).boxHeight===400,'smaller CSS viewport');
f=fixture();check(JSON.parse(f.run(status)).duration===60,'short clip status on nonstandard host/path');
check(f.run(play)==='ok'&&f.v.paused,'pause');
check(f.run(play)==='requested'&&!f.v.paused,'play request');
check(f.run(seek(10))==='ok'&&f.v.currentTime===30,'forward');
check(f.run(seek(-10))==='ok'&&f.v.currentTime===20,'rewind');
f=fixture({seekable:false});check(f.run(seek(10))==='unavailable'&&f.v.currentTime===20,'not seekable');
f=fixture({count:0});check(f.run(webFull)==='unavailable'&&f.clicked()===0,'no media no official click');
f=fixture();check(f.run(webFull)==='ok'&&f.clicked()===1,'official control');
f=fixture({challenge:true});check(f.run(play)==='unavailable'&&!f.v.paused,'challenge no command');
f=fixture({loc:{...location,hostname:'v.youku.com'}});check(f.run(play)==='unavailable','exact host binding');
console.log('PASS: '+n+' playback DOM fixture assertions');
