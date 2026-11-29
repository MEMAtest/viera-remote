import http from 'node:http';
const server=http.createServer((req,res)=>{
 if(req.url==='/nrc/ddd.xml'){res.end('<root><device><manufacturer>Panasonic</manufacturer><modelName>TX-50DX750B</modelName></device></root>');return;}
 let body='';req.on('data',b=>body+=b);req.on('end',()=>{console.log(body.match(/<X_KeyEvent>(.*?)<\/X_KeyEvent>/)?.[1]||'invalid');res.setHeader('Content-Type','text/xml');res.end('<s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/"><s:Body><u:X_SendKeyResponse xmlns:u="urn:panasonic-com:service:p00NetworkControl:1"/></s:Body></s:Envelope>');});
});server.listen(55000,'127.0.0.1',()=>console.log('Mock TV ready (loopback only)'));
