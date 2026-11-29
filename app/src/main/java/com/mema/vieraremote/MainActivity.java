package com.mema.vieraremote;

import android.app.*;
import android.os.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.*;
import android.net.wifi.WifiManager;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.LinkProperties;
import android.view.*;
import android.widget.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private final ExecutorService work=Executors.newSingleThreadExecutor();
    private final List<Button> keys=new ArrayList<>();
    private TextView status; private EditText address; private Button connect,discover;
    private ScrollView remoteScroll;
    private VieraClient tv; private boolean connected=false,busy=false; private volatile boolean closed=false;
    private final int bg=Color.rgb(17,19,22),surface=Color.rgb(39,43,47),text=Color.rgb(242,245,243),accent=Color.rgb(122,224,182);
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);build();if(address.getText().toString().isEmpty())discover();else connect(true);}
    private TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(8),0,dp(8));return t;}
    private void build(){
        LinearLayout shell=new LinearLayout(this);shell.setOrientation(1);shell.setBackgroundColor(bg);shell.setFitsSystemWindows(true);shell.setPadding(dp(16),dp(12),dp(16),0);setContentView(shell);
        LinearLayout root=shell;
        TextView title=label("VIERA Remote",28,text);title.setTypeface(null,Typeface.BOLD);root.addView(title);
        root.addView(label("PANASONIC  /  TX-50DX750B",12,accent));
        status=label("Not connected",14,accent);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);root.addView(status);
        address=new EditText(this);address.setSingleLine(true);address.setHint("TV IP address");address.setHintTextColor(Color.LTGRAY);address.setTextColor(text);address.setInputType(3);address.setText(getPreferences(0).getString("host",""));root.addView(address);
        LinearLayout connection=row(root);connect=button("Connect",()->connect(false));discover=button("Find TV",()->discover());connection.addView(connect,weight());connection.addView(discover,weight());
        shell.addView(button("Connection help",()->new AlertDialog.Builder(this).setTitle("TV not connecting?").setMessage("Keep the Panasonic on and connected to the same home network as this phone.\n\nOn the TV: Menu → Network → TV Remote App Settings → TV Remote → On.\n\nAllow this phone in Remote Device List if prompted. Guest Wi-Fi or a VPN can prevent discovery. The app searches automatically; you can also enter the TV IP from Network Status.").setPositiveButton("Search again",(d,w)->discover()).setNegativeButton("Close",null).show()));
        remoteScroll=new ScrollView(this);remoteScroll.setFillViewport(true);shell.addView(remoteScroll,new LinearLayout.LayoutParams(-1,0,1));
        root=new LinearLayout(this);root.setOrientation(1);root.setPadding(0,dp(8),0,dp(20));remoteScroll.addView(root);
        LinearLayout top=row(root);key(top,"Menu","MENU");key(top,"Home","HOME");key(top,"Input","CHG_INPUT");
        LinearLayout dpad=new LinearLayout(this);dpad.setOrientation(1);dpad.setPadding(dp(36),dp(12),dp(36),dp(12));root.addView(dpad);
        LinearLayout up=row(dpad);spacer(up);key(up,"▲","UP").setContentDescription("Up");spacer(up);
        LinearLayout middle=row(dpad);key(middle,"◀","LEFT").setContentDescription("Left");Button ok=key(middle,"OK","ENTER");ok.setTextColor(bg);ok.setBackground(shape(accent,8));key(middle,"▶","RIGHT").setContentDescription("Right");
        LinearLayout down=row(dpad);spacer(down);key(down,"▼","DOWN").setContentDescription("Down");spacer(down);
        LinearLayout nav=row(root);key(nav,"Back","RETURN");key(nav,"Exit","CANCEL");key(nav,"Options","SUBMENU");
        LinearLayout volume=row(root);key(volume,"Vol −","VOLDOWN");key(volume,"Mute","MUTE");key(volume,"Vol +","VOLUP");
        LinearLayout channel=row(root);key(channel,"CH −","CH_DOWN");key(channel,"Guide","EPG");key(channel,"CH +","CH_UP");
        LinearLayout shortcuts=row(root);key(shortcuts,"Apps","APPS");key(shortcuts,"Info","INFO");key(shortcuts,"Subtitles","STTL");
        LinearLayout colors=row(root);int[] swatches={0xffd9535b,0xff49b87b,0xffe5bc49,0xff4b93cf};String[] names={"RED","GREEN","YELLOW","BLUE"};
        for(int i=0;i<4;i++){Button k=key(colors,"●",names[i]);k.setTextColor(swatches[i]);k.setContentDescription(names[i].toLowerCase()+" button");}
        LinearLayout media=row(root);key(media,"⏪","REW");key(media,"▶","PLAY").setContentDescription("Play");key(media,"Ⅱ","PAUSE").setContentDescription("Pause");key(media,"■","STOP").setContentDescription("Stop");key(media,"⏩","FF");
        for(int i=0;i<3;i++){LinearLayout digits=row(root);for(int j=1;j<=3;j++){int n=i*3+j;key(digits,""+n,"D"+n);}}
        LinearLayout last=row(root);key(last,"Last","R_TUNE");key(last,"0","D0");Button power=button("Power",()->new AlertDialog.Builder(this).setTitle("Toggle TV power?").setMessage("Network wake from standby depends on the TV's Powered On by Apps setting.").setPositiveButton("Power",(d,w)->send("POWER")).setNegativeButton("Cancel",null).show());keys.add(power);last.addView(power,weight());
        LinearLayout help=row(root);help.addView(button("Picture settings",()->new AlertDialog.Builder(this).setTitle("Make the screen less bright").setMessage("Press Menu, select Picture and press OK. Select Backlight, then use Left to reduce it. Brightness adjusts dark detail; Backlight controls the panel's light level. Settings can differ by input and picture mode.").setPositiveButton("Open Menu",(d,w)->send("MENU")).setNegativeButton("Close",null).show()),weight());
        root.addView(button("Connection help",()->new AlertDialog.Builder(this).setTitle("Connect your VIERA").setMessage("1. Turn the TV on and connect it to the same home network as this phone.\n\n2. On the TV: Menu → Network → TV Remote App Settings → TV Remote → On. Allow this phone if Remote Device List asks.\n\n3. Tap Find TV, or enter the TV IP from Network Status. Guest Wi-Fi and VPNs can block access.\n\nThis app uses the classic Panasonic VIERA network protocol. No account, cloud server or infrared hardware is used.").setPositiveButton("OK",null).show()));
        updateKeys();
    }
    private LinearLayout row(LinearLayout parent){LinearLayout r=new LinearLayout(this);r.setPadding(0,dp(3),0,dp(3));parent.addView(r);return r;}
    private LinearLayout.LayoutParams weight(){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(56),1);p.setMargins(dp(3),0,dp(3),0);return p;}
    private void spacer(LinearLayout row){row.addView(new View(this),weight());}
    private Button button(String label,Runnable action){Button b=new Button(this);b.setText(label);b.setTextSize(15);b.setAllCaps(false);b.setTextColor(text);b.setBackground(shape(surface,8));b.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);action.run();});return b;}
    private Button key(LinearLayout row,String label,String code){Button b=button(label,()->send(code));keys.add(b);row.addView(b,weight());return b;}
    private void updateKeys(){for(Button k:keys){k.setEnabled(connected&&!busy);k.setAlpha(connected&&!busy?1f:.35f);}remoteScroll.setVisibility(connected?View.VISIBLE:View.GONE);connect.setEnabled(!busy);discover.setEnabled(!busy);address.setEnabled(!busy);}
    private void task(String message,Runnable action){busy=true;status.setText(message);updateKeys();work.execute(action);}
    private void finish(String message){runOnUiThread(()->{if(closed)return;busy=false;status.setText(message);updateKeys();});}
    private void connect(boolean automatic){final String host=address.getText().toString().trim();connected=false;task("Connecting to "+host+"…",()->{try{VieraClient candidate=new VieraClient(host);String model=candidate.identify();tv=candidate;connected=true;getPreferences(0).edit().putString("host",host).apply();finish("Connected · "+model);}catch(Exception e){if(automatic)runOnUiThread(()->{if(!closed){busy=false;discover();}});else finish("Not connected · "+friendly(e));}});}
    private void send(String code){if(!connected||busy)return;task("Sending…",()->{try{tv.send("NRC_"+code+"-ONOFF");finish("Sent · "+code.replace('_',' '));}catch(Exception e){connected=false;finish("Command failed · "+friendly(e));}});}
    private String friendly(Exception e){if(e instanceof SocketTimeoutException)return "TV did not respond. Check Wi-Fi and TV Remote settings.";return e.getMessage()==null?"Check TV connection":e.getMessage();}
    private void discover(){task("Searching home network…",()->{
        WifiManager.MulticastLock lock=null;
        try{WifiManager wifi=(WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE);if(wifi!=null){lock=wifi.createMulticastLock("viera-discovery");lock.acquire();}
            Set<String> found=new LinkedHashSet<>(); Set<String> checked=new HashSet<>();
            try(DatagramSocket socket=new DatagramSocket()){
                socket.setSoTimeout(400);
                for(String target:new String[]{VieraClient.SERVICE,"urn:schemas-upnp-org:device:MediaRenderer:1","ssdp:all"}){
                    String req="M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\nMAN: \"ssdp:discover\"\r\nMX: 2\r\nST: "+target+"\r\n\r\n";
                    byte[] bytes=req.getBytes(StandardCharsets.US_ASCII);socket.send(new DatagramPacket(bytes,bytes.length,InetAddress.getByName("239.255.255.250"),1900));
                }
                long end=System.currentTimeMillis()+3500;
                while(!closed&&System.currentTimeMillis()<end){try{DatagramPacket packet=new DatagramPacket(new byte[8192],8192);socket.receive(packet);String ip=packet.getAddress().getHostAddress();if(checked.add(ip)){new VieraClient(ip).identify();found.add(ip);}}catch(SocketTimeoutException ignored){}catch(Exception ignored){}}
            }
            if(found.isEmpty()&&!closed){runOnUiThread(()->{if(!closed)status.setText("Checking home Wi-Fi for your TV…");});found.addAll(scanLocalNetwork());}
            runOnUiThread(()->{if(closed)return;busy=false;updateKeys();if(found.isEmpty()){status.setText("No TV reached. Check TV Remote is On and both devices use the same home network, then tap Find TV.");return;}String[] hosts=found.toArray(new String[0]);if(hosts.length==1){address.setText(hosts[0]);connect(false);return;}new AlertDialog.Builder(this).setTitle("Choose your TV").setItems(hosts,(d,w)->{address.setText(hosts[w]);connect(false);}).setNegativeButton("Cancel",null).show();status.setText("Found "+hosts.length+" TV(s)");});
        }catch(Exception e){finish("Discovery failed · "+friendly(e));}finally{if(lock!=null&&lock.isHeld())lock.release();}
    });}
    private Set<String> scanLocalNetwork() throws Exception {
        Set<String> result=ConcurrentHashMap.newKeySet();
        ConnectivityManager manager=(ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
        android.net.Network network=manager.getActiveNetwork();NetworkCapabilities caps=manager.getNetworkCapabilities(network);LinkProperties props=manager.getLinkProperties(network);
        if(props==null||caps==null||(!caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)&&!caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)))return result;
        ExecutorService probes=Executors.newFixedThreadPool(16);
        try{for(android.net.LinkAddress link:props.getLinkAddresses()){
            if(!(link.getAddress() instanceof Inet4Address)||!link.getAddress().isSiteLocalAddress())continue;
            String own=link.getAddress().getHostAddress();String prefix=own.substring(0,own.lastIndexOf('.')+1);
            int mask=-1 << (32-Math.max(24,link.getPrefixLength()));int ownLast=Integer.parseInt(own.substring(own.lastIndexOf('.')+1));
            for(int i=1;i<255;i++){if((i&mask)!=(ownLast&mask))continue;final String ip=prefix+i;if(ip.equals(own))continue;
                probes.submit(()->{if(closed)return;try(Socket socket=new Socket()){socket.connect(new InetSocketAddress(ip,55000),250);new VieraClient(ip).identify();result.add(ip);}catch(Exception ignored){}});
            }
            break;
        }probes.shutdown();probes.awaitTermination(12,TimeUnit.SECONDS);}finally{probes.shutdownNow();}return result;
    }
    @Override public void onDestroy(){closed=true;work.shutdownNow();super.onDestroy();}
}
