package com.tikiyot.vfm;

// 1.13.1: קיצורים — קובצי פקודות בתיקיית "קיצורים" של האופן. 1.16.1: התפריט עבר לתפריט הפקודות האחד (CmdMenu);
// כאן — רק הקבצים: התיקייה, מה שבה (mine), כתיבת קובץ קיצור (write), ורשימה ששינתה שם (listMoved — מחכה לחיבור, מ0.42).
// אסור לו: לגעת בקובצי פקודות של המשתמש מחוץ לתיקייה.


import java.io.File;
import java.util.ArrayList;
import java.util.List;

final class Shortcuts {

    static final String DIR = Paths.SHORTCUTS;

    private Shortcuts() { }

    static File dir() {
        return new File(Paths.settings(), DIR);
    }

    /** הקיצורים שלי — לפי השם. */
    static List<File> mine() {
        List<File> out = new ArrayList<File>();
        File[] all = dir().listFiles();
        if (all != null) for (File f : all) if (f.isFile() && Batch.isBatch(f.getName())) out.add(f);
        java.util.Collections.sort(out);
        return out;
    }


    /**
     * קיצור: קובץ בתיקייה, עם הצלמית והשם (ושורה, אם יש) — ומחזיר אותו (null — נכשל). כבר יש קובץ בשם הזה ובאותה
     * שורה — הוא (לא משכפלים מוכנה שנוספה פעמיים); שם תפוס בתוכן אחר — מספר (לא דורסים).
     */
    static File write(String icon, String name, String line) {
        return write(dir(), icon, name, line);
    }

    /** 1.15.0: בתיקיית קיצורים של אופן כלשהו (הסבת הסביבות — בכל האופנים). */
    static File write(File dir, String icon, String name, String line) {
        String base = name.replaceAll("[/\\\\:*?\"<>|\n\t]", " ").trim();
        if (base.isEmpty()) base = Target.KIND_COMMAND;
        StringBuilder sb = new StringBuilder();
        sb.append(Program.ICON).append(' ').append(icon.isEmpty() ? "▶" : icon).append('\n');
        sb.append(Program.NAME).append(' ').append(name).append('\n');
        sb.append(line).append('\n');
        String text = sb.toString();
        File f = new File(dir, base + "." + Batch.EXT);
        for (int i = 2; f.exists(); i++) {
            try {
                if (!line.isEmpty() && Files.readUtf8(f).equals(text)) return f;
            } catch (Throwable ignored) {
                Log.e("Shortcuts.54", ignored);   // מ0.32: לא בולעים בשקט
            }
            f = new File(dir, base + " (" + i + ")." + Batch.EXT);
        }
        try {
            if (!dir.isDirectory() && !dir.mkdirs()) return null;
            Files.writeAtomic(f, text);
            return f;
        } catch (Throwable e) {
            Log.e("קיצור לבית", e);
            return null;
        }
    }

    /**
     * מ0.42 (ב8; המשתמש, 12.11.2026: "שיעדכן גם רשימות וכפתורים ועדיף שתהיה הודעה על כך"): רשימה או חכמה ששינתה שם במסד
     * של האופן — קובצי הפקודות שפונים אליה מתעדכנים (Verbs.renamed): מה שבתיקיית הקיצורים, וקובצי פקודות שברשימות של האופן
     * ושל אופן התפריטים (הכפתורים). פקודות המערכת — לא. שורות אחרי "אופן" של אופן אחר — לא. s — המסד אחרי שינוי השם.
     * מחזיר את הקבצים שעודכנו (להודעה).
     */
    static List<File> listRenamed(final Store s, final String mode, final long id, final String from, final String to) {
        List<File> done = new ArrayList<File>();
        Store.Item it = s.item(id);
        if (it == null || from == null || to == null || from.equals(to) || (it.type != Store.LIST && it.type != Store.SMART)) return done;
        java.util.Set<String> paths = new java.util.LinkedHashSet<String>();
        for (File f : mine()) paths.add(f.getAbsolutePath());
        commandFiles(s, paths);
        android.content.Context c = Db.app;
        if (c != null && !Db.MENUS_MODE.equals(mode) && Db.dbFile(c, Db.MENUS_MODE).isFile()) {
            SqlStore m = Db.openRead(c, Db.MENUS_MODE);
            try {
                commandFiles(m, paths);
            } finally {
                m.close();
            }
        }
        for (String p : paths) {
            File f = new File(p);
            if (!f.isFile() || Reserved.isSystem(f)) continue;
            try {
                final Store.Item item = it;
                boolean changed = rewrite(f, new Fix() {
                    String in = null;                                              // "אופן" שבקובץ — עד כאן

                    @Override public String line(String l) {
                        List<String> tk = Parse.tokens(Bidi.strip(l).trim());
                        if (tk.size() == 2 && Syntax.MODE.equals(Commands.canonical(tk.get(0)))) {
                            in = tk.get(1).trim();
                            return null;
                        }
                        if (in != null && !in.equals(mode)) return null;
                        return Verbs.renamed(l, s, mode, id, item.type == Store.SMART, from, to);
                    }
                });
                if (changed) done.add(f);
            } catch (Throwable e) {
                Log.e("רשימה ששינתה שם — " + f.getName(), e);   // בכונן
            }
        }
        return done;
    }

    /**
     * מבנה 323: שורה של קובץ פקודות שפונה לאופן בשמו — עם השם החדש; לא פונה — null. מה שנחשב פנייה: אופן "<שם>" (גם אחרי צור / בטל /
     * עדכן / ודא), "אופן:<שם>/…" בדרך של רשימה, ו"רשימה:«<שם>\…»" בתנאי. שורה עם משתנה (%) — לא נוגעים.
     */
    static String modeLine(String line, String from, String to) {
        if (line == null || line.indexOf(from) < 0 || line.indexOf('%') >= 0) return null;
        String out = line.replace(Verbs.MODE_WORD + " \"" + from + "\"", Verbs.MODE_WORD + " \"" + to + "\"");
        for (String end : new String[]{"/", "\\", "\""})
            out = out.replace(Words.DbCmd.MODE_PREFIX + from + end, Words.DbCmd.MODE_PREFIX + to + end);
        for (String end : new String[]{"\\", "/", "»"})
            out = out.replace(Cond.LIST + ":«" + from + end, Cond.LIST + ":«" + to + end);
        List<String> tk = Parse.tokens(Bidi.strip(out).trim());                  // אופן <שם> בלי מרכאות
        if (out.equals(line) && tk.size() == 2 && Syntax.MODE.equals(Commands.canonical(tk.get(0))) && tk.get(1).trim().equals(from))
            out = line.replace(from, to);
        return out.equals(line) ? null : out;
    }

    /**
     * מבנה 323 (המשתמש, 29.11.2026: "כן"): אופן ששינה שם — קובצי הפקודות שפונים אליו מתעדכנים (modeLine): מה שבתיקיית הקיצורים,
     * וקובצי פקודות שברשימות של כל האופנים. פקודות המערכת — לא. מחזיר את הקבצים שעודכנו (להודעה).
     */
    static List<File> modeRenamed(final String from, final String to) {
        List<File> done = new ArrayList<File>();
        java.util.Set<String> paths = new java.util.LinkedHashSet<String>();
        for (File f : mine()) paths.add(f.getAbsolutePath());
        android.content.Context c = Db.app;
        if (c != null) for (String m : Db.dbModes(c)) {
            SqlStore s = null;
            try {
                s = Db.openRead(c, m);
                commandFiles(s, paths);
            } catch (Throwable e) {
                Log.e("אופן ששינה שם — " + m, e);   // בכונן
            } finally {
                if (s != null) s.close();
            }
        }
        for (String p : paths) {
            File f = new File(p);
            if (!f.isFile() || Reserved.isSystem(f)) continue;
            try {
                boolean changed = rewrite(f, new Fix() {
                    @Override public String line(String l) { return modeLine(l, from, to); }
                });
                if (changed) done.add(f);
            } catch (Throwable e) {
                Log.e("אופן ששינה שם — " + f.getName(), e);   // בכונן
            }
        }
        return done;
    }

    /** מבנה 323: תיקון של שורה בקובץ פקודות — השורה החדשה, או null (בלי שינוי). */
    private interface Fix {
        String line(String l);
    }

    /** מבנה 323: המקום האחד שכותב קובץ פקודות אחרי שינוי שם (של רשימה, של אופן) — רק אם שורה השתנתה. */
    private static boolean rewrite(File f, Fix fix) throws Exception {
        String[] lines = Files.readUtf8(f).split("\n", -1);
        boolean changed = false;
        for (int i = 0; i < lines.length; i++) {
            String now = fix.line(lines[i]);
            if (now == null) continue;
            lines[i] = now;
            changed = true;
        }
        if (!changed) return false;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) sb.append(i > 0 ? "\n" : "").append(lines[i]);
        Files.writeAtomic(f, sb.toString());
        return true;
    }

    /** קובצי הפקודות שברשימות של המסד (בכל רשימה, פעם אחת). */
    private static void commandFiles(Store s, java.util.Set<String> out) {
        for (Store.Item l : s.lists())
            for (Store.Member m : s.members(l.id)) {
                if (m.item.type != Store.FILE) continue;
                Store.FileInfo fi = s.file(m.item.id);
                if (fi != null && Batch.isBatch(new File(fi.path).getName())) out.add(fi.path);
            }
    }
}
