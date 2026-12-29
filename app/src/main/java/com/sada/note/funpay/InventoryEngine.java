package com.sada.note.funpay;

import java.util.*;
import java.util.regex.*;

/** Only public item lines and three numeric totals cross this boundary. */
public final class InventoryEngine {
    private static final Map<String,Pattern> names=new LinkedHashMap<>();
    private static final Map<String,String> labels=new LinkedHashMap<>();
    static {
        add("glacier","M416 «Ледник»","ледник[а-я]*|лед|глейшер[а-я]*|гласер|glacier");
        add("m416","M416","м416|m416|эмк[аиуеой]+|мка|эмочка");
        add("mummy","Мумия","муми[яиюей]+|мумк[аиуеой]+|mummy");
        add("xsuit","X-Suit","[xх] ?suit|[xх] ?сь?ют[а-я]*|икс|икс ?сь?ют[а-я]*");
        add("dravion","Dravion","др[аэ]вион[а-я]*|dravion");
        add("awm","AWM","awm|авм|авик[а-я]*|авп");
        add("m24","M24","[мm]24");
        add("m762","M762","[мm]762|берил[а-я]*|beryl");
        add("scar","SCAR-L","scar ?l?|скар(?:л| эль)?");
        add("ace","ACE32","ace ?32|эйс ?32");
        add("sks","СКС","sks|скс");
        add("s12","S12K","s12k|с12к");
        add("vector","Vector","вектор[а-я]*|vector");
        add("muse","Сияющая Муза","муз[аыу]|muse");
        add("godzilla","Годзилла","годзил+а|godzilla");
        add("lambo","Lamborghini","ламб[ауые]|ламборги?ни|lambo|lamborghini");
        add("bugatti","Bugatti","бугат+и|bugatti");
        add("mclaren","McLaren","макларен[а-я]*|mclaren");
    }
    private static void add(String k,String label,String pattern){
        labels.put(k,label);names.put(k,Pattern.compile("(?:^| )(?:"+pattern+")(?: |$)"));
    }
    private static String norm(String s){return s.toLowerCase(Locale.ROOT).replace('ё','е').replaceAll("[^a-zа-я0-9]+"," ").trim();}
    private static final Pattern danger=Pattern.compile("парол|почт|телефон|номер|привяз|логин|данные|вход|доступ|код |цен[ауые]|стоит|скид|торг|продаш|куплю|обмен|продан|password|price|email|login|https?|@|[0-9]{7}");
    private static final Pattern negative=Pattern.compile("(^| )(без|не|нет|возможно|закрыт[а-я]*|заблокирован[а-я]*|locked|no|not|preview|превью|нужен|отсутствует)( |$)");
    private static final Pattern level=Pattern.compile("(?:^| )(?:(?:уров[а-я]*|ур|лвл|lvl|lv|level) ?([1-9])|([1-9]) ?(?:уров[а-я]*|ур|лвл|lvl|lv|звезд[а-я]*|stars?))(?: |$)");
    private static final Pattern kill=Pattern.compile("кил+ ?чат|kill ?(?:feed|chat)|оповещени[а-я]* об уничтожении");
    private static final Pattern scope=Pattern.compile("прицел|scope");
    private static final Pattern hit=Pattern.compile("эффект попадания|hit effect");
    private static final Pattern finish=Pattern.compile("окончательн[а-я]* форм|финальн[а-я]* форм|final form");
    private static final Pattern photo=Pattern.compile("скрин|пруф|фото|покаж|покажи|proof|photo|screenshot");
    private static final Pattern follow=Pattern.compile("уров|(^| )ур( |$)|лвл|lvl|прокачан|level|какой|какая|сколько звезд");
    private static final Pattern count=Pattern.compile("сколько прокач|сколько (?:прокачиваемых |улучшаемых )?оруж|количество прокач|число прокач|how many upgrad");
    private static final Pattern special=Pattern.compile("ящик|лутбокс|макс|фул+|full|max|материал|обвес|планер|рюкзак|шлем|маск[аи]|анимаци|огнен|красн|белая|черная|желтая|[0-9] ?звезд|пдп|pdp|синяя|золотая");
    private static boolean has(Pattern p,String s){return p.matcher(s).find();}
    private static Set<String> keys(String s){
        Set<String> out=new LinkedHashSet<>();
        for(Map.Entry<String,Pattern> e:names.entrySet()) if(has(e.getValue(),s))out.add(e.getKey());
        if(out.contains("glacier"))out.remove("m416");
        return out;
    }
    public static final class Answer {
        public final String text, line;
        public final boolean known, wantsPhoto;
        Answer(String t,String l,boolean k,boolean p){text=t;line=l;known=k;wantsPhoto=p;}
    }
    private static Answer unknown(){return new Answer("По инвентарю не могу подтвердить, уточню и напишу вам.","",false,false);}
    private static Answer total(String name,String n,int max){
        if(!n.matches("[0-9]{1,4}")||Integer.parseInt(n)>max)return unknown();
        return new Answer(name+" — "+n+".","",true,false);
    }
    public static Answer answer(String input,List<String> recent,List<String> lines,String weapons,String collection,String player){
        if(input.length()>240||danger.matcher(input.toLowerCase(Locale.ROOT)).find())return null;
        String q=norm(input);
        if(q.isEmpty())return null;
        Set<String> target=keys(q);
        boolean isCount=has(count,q),isCollection=q.contains("коллекци")||q.contains("collection"),isPlayer=q.matches(".*(?:уровень|лвл|level|ур) (?:акк[а-я]*|персонажа|игрока|account).*");
        if((isCount?1:0)+(isCollection?1:0)+(isPlayer?1:0)+(target.isEmpty()?0:1)>1)return unknown();
        if(isCount)return total("Прокачиваемых оружий",weapons,9999);
        if(isCollection && has(follow,q))return total("Уровень коллекции",collection,300);
        if(isPlayer)return total("Уровень персонажа",player,100);
        boolean wants=has(photo,q);
        if(target.isEmpty() && (has(follow,q)||has(kill,q)||has(scope,q)||has(hit,q)||has(finish,q)||wants)){
            for(String prior:recent){
                String t=norm(prior);
                if(has(count,t)||t.contains("коллекци")||has(danger,t)||t.contains("персонаж"))break;
                target=keys(t);
                if(!target.isEmpty())break;
                if(!has(follow,t)&&!has(kill,t)&&!has(scope,t)&&!has(photo,t))break;
            }
        }
        if(target.isEmpty())return null;
        if(target.contains("xsuit")) target.remove("dravion");
        if(target.contains("awm")) target.remove("dravion");
        if(target.size()!=1 || has(special,q))return unknown();
        String id=target.iterator().next();
        String matched=null;String info="";
        for(String raw:lines){
            String s=norm(raw);
            Set<String> found=keys(s);
            if(!found.contains(id)&&!(id.equals("m416")&&found.contains("glacier")))continue;
            if((id.equals("xsuit") || id.equals("dravion")) && s.matches(".*(?:рюкзак|шлем|планер|маска|backpack|helmet|glider).*"))continue;
            if(id.equals("xsuit") && found.size()>2)continue;
            if(q.contains("dravion") && !found.contains("dravion")) continue;
            if(id.equals("glacier")&&s.matches(".*(?:акм|akm|ump|авм|awm|scar|m24|м24|m762|м762|шлем|рюкзак|планер|костюм).*"))return unknown();
            if(has(danger,s)||has(negative,s)||raw.contains("?")||matched!=null||raw.length()>160)return unknown();
            matched=raw;info=s;
        }
        if(matched==null)return unknown();
        Matcher lv=level.matcher(info);
        String n=lv.find()?(lv.group(1)!=null?lv.group(1):lv.group(2)):"";
        if(lv.find())return unknown();
        String title=labels.get(id);
        StringBuilder result=new StringBuilder(title+" есть");
        if(!n.isEmpty()){
            if(info.contains("звезд")||info.contains("star"))result.append(", звёзд — ").append(n);
            else result.append(", уровень ").append(n);
        }
        else if(has(follow,q))return unknown();
        if(has(negative,q)&&q.contains("без"))return unknown();
        if(has(kill,q)&&!has(kill,info)||has(scope,q)&&!has(scope,info)||has(hit,q)&&!has(hit,info)||has(finish,q)&&!has(finish,info))return unknown();
        if(has(kill,info))result.append(", есть килл-чат");
        if(has(scope,info))result.append(", есть прицел");
        if(has(hit,info))result.append(", есть эффект попадания");
        if(has(finish,info))result.append(", открыта окончательная форма");
        return new Answer(result+".",matched,true,wants);
    }
}
