package com.mema.vieraremote;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;

public final class VieraClient {
    public static final String SERVICE = "urn:panasonic-com:service:p00NetworkControl:1";
    private final String host;
    private final int port;
    public VieraClient(String host) { this(host, 55000); }
    public VieraClient(String host, int port) {
        if (!host.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")) throw new IllegalArgumentException("Enter the TV's IPv4 address, for example 192.168.0.20");
        for (String p : host.split("\\.")) if (Integer.parseInt(p)>255) throw new IllegalArgumentException("Invalid IP address");
        this.host=host; this.port=port;
    }
    public static String envelope(String key) {
        if (!key.matches("NRC_[A-Z0-9_]+-ONOFF")) throw new IllegalArgumentException("Invalid remote key");
        return "<?xml version=\"1.0\" encoding=\"utf-8\"?><s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\"><s:Body><u:X_SendKey xmlns:u=\""+SERVICE+"\"><X_KeyEvent>"+key+"</X_KeyEvent></u:X_SendKey></s:Body></s:Envelope>";
    }
    public String identify() throws Exception {
        String body=request("/nrc/ddd.xml",null);
        Document d=parse(body);
        String maker=tag(d,"manufacturer"), model=tag(d,"modelName"), name=tag(d,"friendlyName");
        if (!maker.toLowerCase().contains("panasonic") && !body.contains(SERVICE)) throw new IOException("This address did not identify as a Panasonic VIERA TV");
        return model.isEmpty()?name:model;
    }
    static Document parse(String body) throws Exception {
        DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();
        String upper=body.toUpperCase(java.util.Locale.ROOT);
        if(upper.contains("<!DOCTYPE") || upper.contains("<!ENTITY")) throw new org.xml.sax.SAXException("DTD declarations are not allowed");
        f.setExpandEntityReferences(false);
        javax.xml.parsers.DocumentBuilder builder=f.newDocumentBuilder();
        builder.setEntityResolver((publicId,systemId)->{throw new org.xml.sax.SAXException("External entities are not allowed");});
        return builder.parse(new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
    }
    static String tag(Document d,String tag) { return d.getElementsByTagName(tag).getLength()==0?"":d.getElementsByTagName(tag).item(0).getTextContent(); }
    public void send(String key) throws Exception {
        String response=request("/nrc/control_0",envelope(key));
        Document d=parse(response);
        if (d.getElementsByTagName("errorCode").getLength()>0 || response.contains(":Fault") || response.contains("<Fault")) throw new IOException("TV rejected the command. Enable TV Remote in the TV's Network settings.");
    }
    private String request(String path,String body) throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL("http",host,port,path).openConnection();
        c.setConnectTimeout(3000); c.setReadTimeout(3000); c.setInstanceFollowRedirects(false);
        try {
            if(body!=null) {
                c.setRequestMethod("POST"); c.setDoOutput(true);
                c.setRequestProperty("Content-Type","text/xml; charset=utf-8");
                c.setRequestProperty("SOAPACTION","\""+SERVICE+"#X_SendKey\"");
                byte[] bytes=body.getBytes(StandardCharsets.UTF_8); c.setFixedLengthStreamingMode(bytes.length);
                try(OutputStream o=c.getOutputStream()) { o.write(bytes); }
            }
            int status=c.getResponseCode();
            if(status==401 || status==403) throw new IOException("TV denied access. Enable TV Remote and allow this phone in Remote Device List. Newer encrypted VIERA models need a different pairing flow.");
            if(status!=200) throw new IOException("TV returned HTTP "+status+". Check TV Remote permission and the TV IP address.");
            try(InputStream in=c.getInputStream(); ByteArrayOutputStream out=new ByteArrayOutputStream()) {
                byte[] b=new byte[4096]; int n;
                while((n=in.read(b))!=-1) { if(out.size()+n>262144) throw new IOException("TV response too large"); out.write(b,0,n); }
                return out.toString("UTF-8");
            }
        } finally { c.disconnect(); }
    }
}
