import {Builder,By,until} from "selenium-webdriver";
import chrome from "selenium-webdriver/chrome.js";
import fs from "node:fs";
const base=process.env.BASE_URL;
if(!base||!/^https:\/\//i.test(base)||/localhost|127\.0\.0\.1/i.test(base))throw Error("BASE_URL must be the live HTTPS Pages URL");
const outDir=new URL("../../Test Results/", import.meta.url).pathname;fs.mkdirSync(outDir+"Screenshots",{recursive:true});fs.mkdirSync(outDir+"Logs",{recursive:true});
const d=await new Builder().forBrowser("chrome").setChromeOptions(new chrome.Options().addArguments("--headless=new","--no-sandbox","--disable-dev-shm-usage")).build(),results=[];
async function run(id,name,fn){let start=Date.now();try{await fn();results.push({id,name,status:"PASS",ms:Date.now()-start});}catch(e){results.push({id,name,status:"FAIL",ms:Date.now()-start,error:String(e)});try{fs.writeFileSync(outDir+"Screenshots/"+id+".png",await d.takeScreenshot(),"base64");}catch{}fs.appendFileSync(outDir+"Logs/selenium.log",id+" "+e+"\n");}}
try{
 await d.get(base);await d.wait(until.elementLocated(By.css("#root")),30000);
 await run("WEB-001","Live site root",async()=>{if(!(await d.findElement(By.css("body")).getText()).trim())throw Error("Empty body");});
 await run("WEB-002","Page title",async()=>{if(!(await d.getTitle()).includes("Fake News Detector"))throw Error(await d.getTitle());});
 for(const [i,label] of ["Dashboard","Analyze","Map","History","Saved","Assistant","Profile"].entries())await run("WEB-NAV-"+(i+1),"Navigation "+label,async()=>{const es=await d.findElements(By.xpath('//*[self::button or @role="button" or self::a][contains(normalize-space(.), "'+label+'")]'));if(!es.length)throw Error("Missing "+label);await es[0].click();});
 for(const [i,w] of [320,375,414,768,1024,1280,1440].entries())await run("WEB-R-"+(i+1),"Responsive "+w,async()=>{await d.manage().window().setRect({width:w,height:900,x:0,y:0});if(await d.executeScript("return document.documentElement.scrollWidth>document.documentElement.clientWidth+2"))throw Error("Horizontal overflow");});
 await run("WEB-RELOAD","Reload",async()=>{await d.navigate().refresh();await d.wait(until.elementLocated(By.css("#root")),10000);});
}finally{fs.writeFileSync(outDir+"selenium-results.json",JSON.stringify(results,null,2));await d.quit();}
const bad=results.filter(x=>x.status==="FAIL").length;console.log("Executed "+results.length+"; failed "+bad);if(bad)process.exitCode=1;
