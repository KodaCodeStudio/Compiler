import {execSync as sh} from 'child_process';
import fs from 'fs';
import * as esbuild from 'esbuild';
const repo='.tiny', rev='8617db333ea6716b54ef9b2daa0ac51991e6776b';
if(!fs.existsSync(repo)){
  sh(`git clone -q https://github.com/edison-manrique/fast-tiny-tts ${repo}`);
  sh(`git -C ${repo} checkout -q ${rev}`);
}
fs.rmSync('dist',{recursive:true,force:true});
fs.mkdirSync('dist/ort',{recursive:true});
fs.mkdirSync('dist/model',{recursive:true});
const m=`${repo}/models/tiny-voca`;
for(const [a,b] of [['onnx/model.onnx','model.onnx'],['config.json','config.json'],['phonemizer/lexicon.tsv','lexicon.tsv']])
  fs.copyFileSync(`${m}/${a}`,`dist/model/${b}`);
const o='node_modules/onnxruntime-web/dist';
for(const f of fs.readdirSync(o)) if(/^ort-wasm.*\.(wasm|mjs)$/.test(f)) fs.copyFileSync(`${o}/${f}`,`dist/ort/${f}`);
await esbuild.build({entryPoints:['src/app.js'],bundle:true,splitting:true,format:'esm',platform:'browser',target:'es2022',minify:true,outdir:'dist',nodePaths:['node_modules']});
fs.copyFileSync('src/index.html','dist/index.html');
const list=fs.readdirSync('dist',{recursive:true}).filter(f=>fs.statSync(`dist/${f}`).isFile()).map(f=>f.replaceAll('\\','/'));
fs.writeFileSync('dist/files.json',JSON.stringify(['./',...list]));
fs.writeFileSync('dist/sw.js',fs.readFileSync('src/sw.js','utf8').replace('__V__',Date.now()));
