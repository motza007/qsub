package com.pmdeveloper.qsub;

import android.content.Context;

import com.pmdeveloper.qsub.SubtitleModels.SubtitleCue;
import com.pmdeveloper.qsub.SubtitleModels.SubtitlePosition;
import com.pmdeveloper.qsub.SubtitleModels.SubtitleProject;
import com.pmdeveloper.qsub.SubtitleModels.SubtitleStyle;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Offline JSON persistence for subtitle projects inside filesDir/qsub_projects.json.
 */
public final class SubtitleRepository {
    private static final String FILE_NAME = "qsub_projects.json";
    private final File file;

    public SubtitleRepository(Context ctx) {
        this.file = new File(ctx.getApplicationContext().getFilesDir(), FILE_NAME);
    }

    public synchronized List<SubtitleProject> loadAll() {
        List<SubtitleProject> list = new ArrayList<>();
        if (!file.exists()) return list;
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            try (FileInputStream fis = new FileInputStream(file)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = fis.read(buf)) > 0) bos.write(buf, 0, n);
            }
            String raw = bos.toString(StandardCharsets.UTF_8.name());
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                SubtitleProject p = new SubtitleProject();
                p.id = o.optString("id", p.id);
                p.title = o.optString("title", "Clip");
                p.mediaUri = o.optString("mediaUri", "");
                p.isVideo = o.optBoolean("isVideo", true);
                p.durationMs = o.optLong("durationMs", 0L);
                p.style = SubtitleStyle.fromName(o.optString("style", "TIKTOK_POP"));
                p.position = SubtitlePosition.fromName(o.optString("position", "BOTTOM"));
                p.fontSizeSp = o.optInt("fontSizeSp", 18);
                p.maxCharsPerLine = o.optInt("maxCharsPerLine", 34);
                p.cleanFillers = o.optBoolean("cleanFillers", true);
                p.updatedAt = o.optLong("updatedAt", System.currentTimeMillis());
                JSONArray cuesArr = o.optJSONArray("cues");
                if (cuesArr != null) {
                    for (int j = 0; j < cuesArr.length(); j++) {
                        JSONObject co = cuesArr.getJSONObject(j);
                        p.cues.add(new SubtitleCue(
                                co.optString("id", ""),
                                co.optLong("startMs", 0L),
                                co.optLong("endMs", 1000L),
                                co.optString("text", "")
                        ));
                    }
                }
                list.add(p);
            }
        } catch (Throwable ignored) {}
        return list;
    }

    public synchronized void saveAll(List<SubtitleProject> projects) {
        try {
            JSONArray arr = new JSONArray();
            if (projects != null) {
                int max = Math.min(projects.size(), 40);
                for (int i = 0; i < max; i++) {
                    SubtitleProject p = projects.get(i);
                    JSONObject o = new JSONObject();
                    o.put("id", p.id);
                    o.put("title", p.title);
                    o.put("mediaUri", p.mediaUri);
                    o.put("isVideo", p.isVideo);
                    o.put("durationMs", p.durationMs);
                    o.put("style", p.style != null ? p.style.name() : "TIKTOK_POP");
                    o.put("position", p.position != null ? p.position.name() : "BOTTOM");
                    o.put("fontSizeSp", p.fontSizeSp);
                    o.put("maxCharsPerLine", p.maxCharsPerLine);
                    o.put("cleanFillers", p.cleanFillers);
                    o.put("updatedAt", p.updatedAt);
                    JSONArray ca = new JSONArray();
                    for (SubtitleCue c : p.cues) {
                        JSONObject co = new JSONObject();
                        co.put("id", c.id);
                        co.put("startMs", c.startMs);
                        co.put("endMs", c.endMs);
                        co.put("text", c.text);
                        ca.put(co);
                    }
                    o.put("cues", ca);
                    arr.put(o);
                }
            }
            try (FileOutputStream fos = new FileOutputStream(file)) {
                fos.write(arr.toString().getBytes(StandardCharsets.UTF_8));
                fos.flush();
            }
        } catch (Throwable ignored) {}
    }

    public synchronized void upsert(SubtitleProject project) {
        if (project == null) return;
        project.updatedAt = System.currentTimeMillis();
        List<SubtitleProject> all = loadAll();
        all.removeIf(p -> p.id.equals(project.id));
        all.add(0, project);
        saveAll(all);
    }

    public synchronized void deleteById(String id) {
        if (id == null) return;
        List<SubtitleProject> all = loadAll();
        all.removeIf(p -> p.id.equals(id));
        saveAll(all);
    }
}
