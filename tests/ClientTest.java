package com.mema.vieraremote;
import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
public class ClientTest {
    public static void main(String[] args) throws Exception {
        AtomicInteger sent=new AtomicInteger(),mode=new AtomicInteger();
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/nrc/ddd.xml",e->{byte[] b="<root><device><manufacturer>Panasonic</manufacturer><modelName>TX-50DX750B</modelName></device></root>".getBytes();e.sendResponseHeaders(200,b.length);e.getResponseBody().write(b);e.close();});
        server.createContext("/nrc/control_0",e->{
            String body=new String(e.getRequestBody().readAllBytes(),StandardCharsets.UTF_8);
            if(!body.contains("<X_KeyEvent>NRC_MENU-ONOFF</X_KeyEvent>") || !e.getRequestHeaders().getFirst("SOAPACTION").equals("\""+VieraClient.SERVICE+"#X_SendKey\"")) throw new AssertionError("Wire contract mismatch");
            sent.incrementAndGet();int status=mode.get()==1?403:200;
            byte[] b=(mode.get()==2?"<Fault><errorCode>500</errorCode></Fault>":"<response/>").getBytes();e.sendResponseHeaders(status,b.length);e.getResponseBody().write(b);e.close();});
        server.start();
        try {
            VieraClient c=new VieraClient("127.0.0.1",server.getAddress().getPort());
            if(!c.identify().equals("TX-50DX750B"))throw new AssertionError();
            c.send("NRC_MENU-ONOFF");if(sent.get()!=1)throw new AssertionError("Unexpected replay");
            for(int m=1;m<=2;m++){mode.set(m);try{c.send("NRC_MENU-ONOFF");throw new AssertionError("Accepted rejected command");}catch(java.io.IOException expected){}}
            for(String host:new String[]{"example.com","192.168.0.300","127.0.0.1:80","127.0.0.1/path"}) {try{new VieraClient(host);throw new AssertionError("Invalid host allowed");}catch(IllegalArgumentException expected){}}
            try{c.send("<unsafe>");throw new AssertionError();}catch(IllegalArgumentException expected){}
            try{VieraClient.parse("<!DOCTYPE root [<!ENTITY x SYSTEM 'file:///etc/passwd'>]><root>&x;</root>");throw new AssertionError("DTD accepted");}catch(org.xml.sax.SAXException expected){}
            System.out.println("PASS: device identification, SOAP wire contract, no replay, access denial, SOAP faults, host/key validation, XXE rejection");
        }finally{server.stop(0);}
    }
}
