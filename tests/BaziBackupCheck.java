package com.jianyi.yixue.app;

import org.json.JSONArray;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;

/** Standalone Android-runtime check of the backup codec, without touching user data. */
public final class BaziBackupCheck {
    private static void expect(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception {
        BaziEngine.Chart chart=BaziEngine.chart("甲子","丙寅","戊辰","庚申");
        BaziArchive.Record r=new BaziArchive.Record();r.pillars=chart.pillars;r.source="手动四柱";r.gender="性别不指定";r.place="";r.fortune="";r.label="家人";
        r.id=BaziInputContext.storageKey(chart.key(),r.source,r.gender,r.place);r.createdAt=1000;r.updatedAt=1000;
        JSONArray history=new JSONArray().put(new JSONObject().put("role","user").put("content","如何安排学习？")).put(new JSONObject().put("role","assistant").put("content","先做计划。"));
        JSONArray sessions=new JSONArray().put(new JSONObject().put("history",history).put("saved_at",1000));
        JSONObject chats=new JSONObject().put("current",history).put("sessions",sessions).put("draft","还想问什么").put("legacy",history);
        JSONObject item=new JSONObject().put("chart",BaziArchive.recordJson(r)).put("chats",chats);
        BackupCodec.Bundle original=new BackupCodec.Bundle();original.baziCharts.add(item);
        byte[] bytes=BackupCodec.encode(original,1000);
        BackupCodec.Bundle restored=(BackupCodec.Bundle)BackupCodec.decode(bytes);
        expect(restored.isEmpty()&&restored.baziCharts.size()==1,"bazi-only backup survives");
        JSONObject back=restored.baziCharts.get(0);expect(back.getJSONObject("chart").getString("label").equals("家人"),"label round trip");
        expect(back.getJSONObject("chats").getJSONArray("sessions").length()==1&&back.getJSONObject("chats").getString("draft").equals("还想问什么"),"AI sessions and draft round trip");
        JSONObject root=new JSONObject(new String(bytes,StandardCharsets.UTF_8));root.put("version",2);root.remove("bazi_charts");
        expect(((BackupCodec.Bundle)BackupCodec.decode(root.toString().getBytes(StandardCharsets.UTF_8))).baziCharts.isEmpty(),"v2 remains readable");
        root.put("version",1);root.remove("ai_sessions");expect(((BackupCodec.Bundle)BackupCodec.decode(root.toString().getBytes(StandardCharsets.UTF_8))).baziCharts.isEmpty(),"v1 remains readable");
        boolean rejected=false;JSONObject invalid=new JSONObject(item.toString());invalid.getJSONObject("chart").put("id","wrong");
        try{BaziArchive.validateBackup(invalid);}catch(Exception e){rejected=true;}expect(rejected,"reject altered identity");
        System.out.println("BaziBackupCheck OK");
    }
}
