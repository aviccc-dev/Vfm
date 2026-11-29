package com.tikiyot.vfm;

// 1.13.0: פקודות הפתיחה בעברית — פועל אחד ומילות סוג קבועות (המשתמש, 15.10: "אם כבר עוברים לעברית — אפשר
// להתחיל"). שלושה פעלים, כל אחד לדבר אחד ("'פתח או צור' — עמום"):
//   פתח   — רק מה שקיים:  פתח מסך הבית · פתח רשימה לימוד/הערות · פתח רשימה חכמה אחרונים · פתח תיקייה <מסלול>
//            (לא קיים — הודעה, בלי יצירה). לרשימה — גם "מיון:<שם המיון>" (למשל מיון:הסדר שלי).
//   צור   — לא משכפל לעולם. הזהות של רשימה חכמה = ההגדרות שלה: יש רשימה עם אותן הגדרות — נפתחת הקיימת;
//            אין — נוצרת ונפתחת; אותו שם עם הגדרות אחרות — רשימה אחרת, והשם מקבל מספר.  צור רשימה חכמה "שם" <תנאי>
//            "צור רשימה" בלי שם — החלון של "רשימה חדשה".
//   עדכן  — שינוי ההגדרות של רשימה חכמה קיימת, רק במפורש:  עדכן רשימה חכמה "שם" <תנאי>
//   מצא   — מה שעונה לתנאים, כרשימה זמנית, בלי לשמור:  מצא סוג:ספרים תאריך:שבוע
//   חזור · הרץ <קובץ פקודות> · הוסף מהכונן / מחיפוש (במסד — DbVerbs) · צור רשימה.
// כפתור = שורת פקודה (המשתמש: "יש כמה פקודות שנמצאות בכפתורים בלי פקודות"); גם קובץ פקודות מכיר אותן — כ־START:
// נפתחות בסוף ההרצה. המסכים: הבית · חיפוש · פקודות · קבצים פיזיים · קבצים וירטואליים · הגדרות · סל.
// אחראי: לפענח ולתאר את פקודות הפתיחה. הביצוע על המסך — VerbsUi (מבנה 13). אסור לו: לפתוח מסכים; לשנות קבצים בכונן (זה Batch, דרך Physical).

import android.content.Context;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class Verbs {

    static final String OPEN = "פתח", CREATE = "צור", UPDATE = "עדכן", FIND = "מצא", BACK = "חזור",   // תחביר
            RUN = "הרץ", ADD = "הוסף";   // תחביר
    /**
     * מבנה 233 (המשתמש, 17.11.2026: "אולי עצב" · "אין צורך לשמור לקבצים ישנים"): "עצב" — הפועל של העיצוב, לבד; /עיצוב: יצא
     * מ"עדכן" (שמשנה פרטים של רשימה). מבנה 246: "עצב "<אופן>\<רשימה>\…" /עיצוב:"<שם>"…" — הדרך מתחילה באופן ("אופן הוא הבית").
     */
    static final String SHAPE = "עצב";   // תחביר
    /** מבנה 236: "עצב תוכנה /…" — מעל כל האופנים; "עצב "<אופן>" /…" — מעל כל הרשימות של האופן (מבנה 246). */
    static final String PROGRAM_WORD = "תוכנה";   // תחביר
    static final String SCREEN = "מסך", LIST = "רשימה", SMART_WORD = "חכמה", FOLDER = "תיקייה";   // תחביר
    /** 1.17.0: "פתח תפריט <רשימה ב'שמור לתוכנה'>" · "צור פקודה" (המילון, 23). */
    static final String MENU = "תפריט", CMD_WORD = "פקודה";   // תחביר
    /** מ0.19: "פתח כלי "<סוג>" /מפתח:ערך…" — כלי (כפולים, פס, אפליקציה…) כפקודה. */
    static final String TOOL = "כלי";   // תחביר
    /** מ0.37: "צור רעיון "<טקסט>" "<רשימה>"" · "צור כותרת "<טקסט>" "<רשימה>"" — שורה ברשימה שאינה קובץ. */
    static final String NOTE_WORD = "רעיון", TITLE_WORD = "כותרת";   // תחביר
    /** מ0.42: "צור אופן "<שם>"" — אופן חדש (מסד עם בית); קיים — בלי שינוי. בקובץ — לא נפתח; מכפתור — נפתח. */
    static final String MODE_WORD = "אופן";   // תחביר
    static final String S_HOME = "הבית", S_SEARCH = "חיפוש", S_COMMANDS = "פקודות", S_DISK = "קבצים פיזיים",   // תחביר
            S_VIRTUAL = "קבצים וירטואליים", S_SETTINGS = "הגדרות", S_TRASH = "סל", S_EDITOR = "עורך פקודות",   // תחביר
            S_BACKUPS = "גיבויים", S_DIAG = "אבחון", S_LAB = "מעבדה", S_PLUGINS = "תוספים";   // תחביר — מ0.37; מ0.38: מעבדה; מ0.40: תוספים
    static final String[] SCREENS = {S_HOME, S_SEARCH, S_COMMANDS, S_DISK, S_VIRTUAL, S_SETTINGS, S_TRASH, S_EDITOR, S_BACKUPS, S_DIAG, S_PLUGINS, S_LAB};
    /** מ0.41: שני מסכים שאין להם "פתח מסך" — לשורות של מסך ("רשימה / שורה למטה 1"); יחד עם SCREENS — כל שמות המסכים. */
    static final String S_LIST_SCREEN = "רשימה", S_SMART_SCREEN = "רשימה חכמה";   // תחביר
    /** מ0.40: "פתח תוסף ["<שם>" ["<גרסה>"]]" — מסך התוספים (בלי שם — הרשימה; בלי גרסה — החדש). כמו "פתח מסך תוספים". */
    static final String PLUGIN = "תוסף";   // תחביר
    static final String A_DRIVE = "מהכונן", A_SEARCH = "מחיפוש";   // תחביר
    static final String SORT = "מיון:";   // תחביר
    /**
     * מ0.40: "צור/עדכן רשימה …" בלי לפתוח אותה בסוף (המשתמש: "בתור אופציה"). בקובץ — רק הכתיבה; מכפתור — רק הודעה. למשל
     * המריץ של תוסף: יוצר את הרשימה החכמה שממנה הוא מעביר, ופותח רק את התוסף.
     */
    static final String NO_OPEN = "/בלי-לפתוח";   // תחביר
    /** מבנה 316: עם המתג — הגיבוי של אופן בשם הזה חוזר גם לרשימה "שחזור" (האופן עצמו נפתח חדש). היה: */
    /** מבנה 48: צור אופן "<שם>" /מגיבוי — יש גיבוי של אופן בשם הזה: ממשיכים ממנו (בלי המתג — השורה נכשלת ואומרת זאת). */
    static final String FROM_BACKUP = "/מגיבוי";   // תחביר

    /** סוגי הפקודה אחרי הפענוח. */
    static final String K_SCREEN = "screen", K_LIST = "list", K_SMART = "smart", K_FOLDER = "folder", K_FIND = "find",
            K_BACK = "back", K_RUN = "run", K_NEW_LIST = "newlist", K_ADD = "add", K_MENU = "menu", K_NEW_CMD = "newcmd", K_TOOL = "tool",
            K_NOTE = "note", K_TITLE = "title", K_MODE = "mode",
            /** מבנה 236: "עצב תוכנה". */
            K_PROGRAM = "program";

    static final class Cmd {
        String verb = "", kind = "", arg = "", sort = "", cond = "";
        /** מ0.40: "פתח תוסף "<שם>" "<גרסה>"" — הגרסה (ריק — החדש). */
        String ver = "";
        /** מ0.40: /בלי-לפתוח — כותבים, ולא פותחים בסוף. */
        boolean noOpen;
        /** מבנה 48: /מגיבוי — ב"צור אופן". */
        boolean fromBackup;
        /** מבנה 104: /תפוס:<ערך> — ב"צור רשימה חכמה": מה עושים כשיש כבר רשימה חכמה בשם הזה ("" — לעצור). */
        String taken = "";
        /** מבנה 113: "עדכן רשימה" — מה שנכתב לשינוי (E_NAME, Store.P_ICON, P_DESC, P_WHY); מה שאינו כאן — נשאר. */
        java.util.Map<String, String> edit;
        /** שגיאת תחביר — או null. */
        String error;
    }

    /** מבנה 113: "עדכן רשימה "<דרך>" /שם:… /צלמית:… /תיאור:… /למה:…" — המתגים. */
    static final String SW_NAME = "/שם:", SW_ICON = "/צלמית:", SW_DESC = "/תיאור:", SW_WHY = "/למה:";   // תחביר
    static final String E_NAME = "name";
    /** מבנה 121: /מקום:למעלה|למטה|לראש|לסוף — המקום של הרשימה בתוך הרשימה שהיא בה (סדר ידני). מבנה 233: /עיצוב:"<שם>" — של "עצב" ("" — לרשת). */
    static final String SW_PLACE = "/מקום:", SW_DESIGN = "/עיצוב:", E_PLACE = "place";   // תחביר
    /**
     * מבנה 235: המראה של רשימה ב"עצב" — מעל העיצוב שלה. כל מתג — מפתח של קובץ העיצוב (Design); "" — לרשת. הכתב:
     * גודל, משקל וגופן, בכל סדר, מופרדים בפסיק ("16,מודגש,"דוד"").
     */
    static final String SW_COLS = "/טורים:", SW_GAP = "/ריווח:", SW_ICON_SIZE = "/גודל-צלמית:", SW_T_TITLE = "/כתב-כותרת:",   // תחביר
            SW_T_NAME = "/כתב-שם:", SW_T_DATA = "/כתב-נתונים:", SW_T_GROUP = "/כתב-קבוצה:",   // תחביר — מבנה 239: כותרת קבוצה
            SW_T_TAG = "/כתב-תווית:";   // תחביר — מבנה 249: תווית הסוג
    /** מבנה 237: הצבעים — רק לכל התוכנה ולאופן: /מראה:בהיר|כהה · /צבע:"<תפקיד>"=#RRGGBB ("" אחרי = — לרשת). */
    static final String SW_MODE_LOOK = "/מראה:", SW_COLOR = "/צבע:";   // תחביר
    /** מבנה 250: /תווית:"<סוג>"="<נוסח>" — הנוסח של תווית הסוג; "" — כמו במילון. */
    static final String SW_WORDING = "/תווית:";   // תחביר
    /** ב־Cmd.edit: מפתח של המראה — "look:" ואחריו המפתח של קובץ העיצוב. */
    static final String E_LOOK = "look:";

    /** מבנה 254: המתג של מפתח מ־Design.SHAPE_KEYS — שם המפתח, עם "-" במקום רווח ("סביב הצלמית" ← "/סביב-הצלמית:"). */
    static String shapeSwitch(String key) {
        return "/" + key.replace(' ', '-') + ":";
    }

    /** מבנה 235: מתג של המראה ← המפתח שלו בקובץ העיצוב (הכתב — הקידומת; הגודל, המשקל והגופן נוספים לפי הערך). */
    private static String lookKey(String w) {
        for (String k : Design.SHAPE_KEYS) if (w.startsWith(shapeSwitch(k))) return k;   // מבנה 254
        return w.startsWith(SW_COLS) ? Design.K_COLS : w.startsWith(SW_GAP) ? Design.K_GAP : w.startsWith(SW_ICON_SIZE) ? Design.K_ICON
                : w.startsWith(SW_T_TITLE) ? Design.T_TITLE + ":" : w.startsWith(SW_T_NAME) ? Design.T_NAME + ":"
                : w.startsWith(SW_T_DATA) ? Design.T_DATA + ":" : w.startsWith(SW_T_GROUP) ? Design.T_GROUP + ":"
                : w.startsWith(SW_T_TAG) ? Design.T_TAG + ":" : null;
    }

    /** "16,מודגש,"דוד"" ← גודל, משקל, גופן (מה שכתוב); ריק — שלושתם יוצאים (לרשת). */
    private static void putText(java.util.Map<String, String> edit, String who, String v) {
        String size = "", weight = "", font = "";
        for (String part : v.split(",")) {
            String p = unquote(part);
            if (p.isEmpty()) continue;
            if (p.matches("\\d+") && Integer.parseInt(p) < Design.WEIGHT[0]) size = p;
            else if (p.matches("\\d+") || p.equals(Design.W_LIGHT) || p.equals(Design.W_REG) || p.equals(Design.W_MED) || p.equals(Design.W_BOLD)) weight = p;
            else font = p;
        }
        boolean clear = v.trim().isEmpty() || unquote(v).isEmpty();
        if (clear || !size.isEmpty()) edit.put(E_LOOK + who + " " + Design.K_SIZE, size);
        if (clear || !weight.isEmpty()) edit.put(E_LOOK + who + " " + Design.K_WEIGHT, weight);
        if (clear || !font.isEmpty()) edit.put(E_LOOK + who + " " + Design.K_FONT, font);
    }
    static final String[] PLACES = {"למעלה", "למטה", "לראש", "לסוף"};   // תחביר — לפי הסדר של DbMore.UP … BOTTOM

    /** מבנה 121: המילה של /מקום: ← DbMore.UP … BOTTOM; ‎-1 — לא מוכרת. */
    static int place(String word) {
        for (int i = 0; i < PLACES.length; i++) if (PLACES[i].equals(word == null ? "" : word.trim())) return i;
        return -1;
    }

    private Verbs() { }

    /** האם השורה מתחילה באחד הפעלים (ואז היא שלנו, לא של המנוע הישן). */
    static boolean isVerb(String line) {
        String w = first(line);
        return w.equals(OPEN) || w.equals(CREATE) || w.equals(UPDATE) || w.equals(FIND) || w.equals(BACK)
                || w.equals(RUN) || w.equals(ADD) || w.equals(SHAPE);
    }

    private static String first(String line) {
        String s = line == null ? "" : line.trim();
        int i = s.indexOf(' ');
        return i < 0 ? s : s.substring(0, i);
    }

    private static String after(String s, String word) {
        s = s.trim();
        return s.length() <= word.length() ? "" : s.substring(word.length()).trim();
    }

    private static boolean starts(String s, String word) {
        return s.equals(word) || s.startsWith(word + " ");
    }

    private static String unquote(String s) {
        s = s.trim();
        if (s.length() >= 2 && ((s.startsWith("\"") && s.endsWith("\"")) || (s.startsWith("«") && s.endsWith("»"))))
            return s.substring(1, s.length() - 1).trim();
        return s;
    }

    /** "מיון:…" בסוף השורה — יורד ממנה ונשמר בנפרד. */
    private static String takeSort(Cmd c, String rest) {
        int i = rest.indexOf(SORT);
        if (i < 0 || (i > 0 && rest.charAt(i - 1) != ' ')) return rest;
        c.sort = unquote(rest.substring(i + SORT.length()));
        return rest.substring(0, i).trim();
    }

    /** שם ראשון (במרכאות, או מילה אחת) והשאר. */
    private static String[] nameAndRest(String rest) {
        rest = rest.trim();
        if (rest.startsWith("\"") || rest.startsWith("«")) {
            char close = rest.charAt(0) == '"' ? '"' : '»';
            int j = rest.indexOf(close, 1);
            if (j > 0) return new String[]{rest.substring(1, j).trim(), rest.substring(j + 1).trim()};
        }
        int sp = rest.indexOf(' ');
        return sp < 0 ? new String[]{rest, ""} : new String[]{rest.substring(0, sp), rest.substring(sp + 1).trim()};
    }

    static Cmd parse(String line) {
        Cmd c = new Cmd();
        String s = Bidi.strip(line == null ? "" : line).trim();
        c.verb = first(s);
        String rest = after(s, c.verb);
        String bare = (" " + rest + " ").replace(" " + NO_OPEN + " ", " ").trim();   // מ0.40: מילה בפני עצמה, בכל מקום בשורה
        if (!bare.equals(rest)) {
            c.noOpen = true;
            rest = bare;
        }
        bare = (" " + rest + " ").replace(" " + FROM_BACKUP + " ", " ").trim();   // מבנה 48
        if (!bare.equals(rest)) {
            c.fromBackup = true;
            rest = bare;
        }
        for (String w : rest.split(" ")) {                                       // מבנה 104: /תפוס:<ערך> — כמו בהעתקת קבצים
            if (!w.startsWith(Syntax.SW_TAKEN)) continue;
            if (!Parse.takenValue(w)) c.error = Parse.takenUnknown(w);
            else c.taken = w.substring(Syntax.SW_TAKEN.length());
            rest = (" " + rest + " ").replace(" " + w + " ", " ").trim();
        }
        if (c.verb.equals(BACK)) {
            c.kind = K_BACK;
        } else if (c.verb.equals(FIND)) {
            c.kind = K_FIND;
            c.cond = takeSort(c, rest);
            if (c.cond.isEmpty()) c.error = Words.Verb.usage(FIND);
        } else if (c.verb.equals(RUN)) {
            c.kind = K_RUN;
            c.arg = unquote(rest);
            if (c.arg.isEmpty()) c.error = Words.Verb.usage(RUN);
        } else if (c.verb.equals(ADD)) {
            c.kind = K_ADD;
            c.arg = rest;
            if (!rest.equals(A_DRIVE) && !rest.equals(A_SEARCH)) c.error = Words.Verb.usage(ADD);
        } else if (c.verb.equals(OPEN)) {
            if (starts(rest, SCREEN)) {
                c.kind = K_SCREEN;
                String r = after(rest, SCREEN);
                for (String sc : SCREENS)
                    if (starts(r, sc)) {
                        c.arg = sc;
                        c.cond = unquote(after(r, sc));                         // קבצים פיזיים / וירטואליים — תיקייה (לא חובה)
                    }
                if (c.arg.isEmpty()) c.error = Words.Verb.unknownScreen(r);
            } else if (starts(rest, PLUGIN)) {                                // מ0.40: "פתח תוסף "עורך אינטראקטיבי" ["4"]"
                c.kind = K_SCREEN;
                c.arg = S_PLUGINS;
                String r = after(rest, PLUGIN);                                  // בלי מרכאות — כל השאר הוא השם (כמו עד כאן)
                String[] nv = r.startsWith("\"") || r.startsWith("«") ? nameAndRest(r) : new String[]{r, ""};
                c.cond = nv[0];
                c.ver = unquote(nv[1]);
            } else if (starts(rest, S_EDITOR)) {                              // 1.28.0: "פתח עורך פקודות" (גם בלי "מסך")
                c.kind = K_SCREEN;
                c.arg = S_EDITOR;
            } else if (starts(rest, TOOL)) {                                  // מ0.19: כלי כפקודה
                c.kind = K_TOOL;
                c.arg = after(rest, TOOL);
                List<String> tk = Parse.tokens(c.arg);
                if (tk.isEmpty() || !Target.isKind(tk.get(0))) c.error = Words.Verb.usage(OPEN);
            } else if (starts(rest, MENU)) {                                  // 1.17.0
                c.kind = K_MENU;
                c.arg = unquote(after(rest, MENU));
            } else if (starts(rest, LIST + " " + SMART_WORD)) {
                c.kind = K_SMART;
                c.arg = unquote(takeSort(c, after(rest, LIST + " " + SMART_WORD)));
            } else if (starts(rest, LIST)) {
                c.kind = K_LIST;
                c.arg = unquote(takeSort(c, after(rest, LIST)));
            } else if (starts(rest, FOLDER)) {
                c.kind = K_FOLDER;
                c.arg = unquote(after(rest, FOLDER));
            } else {
                c.error = Words.Verb.usage(OPEN);
            }
            if (c.error == null && !c.kind.equals(K_SCREEN) && c.arg.isEmpty()) c.error = Words.Verb.usage(OPEN);
        } else if (c.verb.equals(CREATE) || c.verb.equals(UPDATE) || c.verb.equals(SHAPE)) {
            if (!c.verb.equals(SHAPE) && starts(rest, LIST + " " + SMART_WORD)) {   // מבנה 233: רשימה חכמה — מוצגת במסך החיפוש (העיצוב הכללי)
                c.kind = K_SMART;
                String[] nr = nameAndRest(takeSort(c, after(rest, LIST + " " + SMART_WORD)));
                c.arg = nr[0];
                c.cond = nr[1];
                if (c.arg.isEmpty() || c.cond.isEmpty()) c.error = Words.Verb.usage(c.verb);
            } else if (c.verb.equals(UPDATE) && starts(rest, LIST)) {         // מבנה 113: עדכן רשימה "<דרך>" /שם: /צלמית: /תיאור: /למה:
                c.kind = K_LIST;
                c.edit = new java.util.LinkedHashMap<String, String>();
                for (String w : Parse.tokens(after(rest, LIST))) {
                    String key = w.startsWith(SW_NAME) ? E_NAME : w.startsWith(SW_ICON) ? Store.P_ICON : w.startsWith(SW_DESC) ? Store.P_DESC
                            : w.startsWith(SW_WHY) ? Store.P_WHY : w.startsWith(SW_PLACE) ? E_PLACE : null;
                    if (key != null) c.edit.put(key, w.substring(w.indexOf(':') + 1));
                    else if (w.startsWith("/") || !c.arg.isEmpty()) c.error = Words.Verb.usage(UPDATE);
                    else c.arg = unquote(w);
                }
                boolean picked = Parse.var(Syntax.V_SELECTED).equals(c.arg);     // מהמסך — מה שבטופס, מהבחירה
                if (c.arg.isEmpty() || (c.edit.isEmpty() && !picked) || (c.edit.containsKey(E_NAME) && c.edit.get(E_NAME).trim().isEmpty())
                        || (c.edit.containsKey(E_PLACE) && place(c.edit.get(E_PLACE)) < 0))
                    c.error = Words.Verb.usage(UPDATE);                          // שם ריק בשורה — שגיאה (ה4); מקום לא מוכר
            } else if (c.verb.equals(UPDATE) && starts(rest, MODE_WORD)) {    // מבנה 321: עדכן אופן "<שם>" /שם:"<חדש>" — שינוי שם של אופן
                c.kind = K_MODE;
                c.edit = new java.util.LinkedHashMap<String, String>();
                for (String w : Parse.tokens(after(rest, MODE_WORD))) {
                    if (w.startsWith(SW_NAME)) c.edit.put(E_NAME, unquote(w.substring(SW_NAME.length())));
                    else if (w.startsWith("/") || !c.arg.isEmpty()) c.error = Words.Verb.usage(UPDATE);
                    else c.arg = unquote(w);
                }
                if (c.arg.isEmpty() || !c.edit.containsKey(E_NAME) || c.edit.get(E_NAME).trim().isEmpty()) c.error = Words.Verb.usage(UPDATE);
            } else if (c.verb.equals(CREATE) && starts(rest, MODE_WORD)) {    // מ0.42
                c.kind = K_MODE;
                c.arg = unquote(after(rest, MODE_WORD));
                if (c.arg.isEmpty()) c.error = Words.Verb.usage(c.verb);
            } else if (c.verb.equals(SHAPE)) {
                // מבנה 246 (המשתמש, 17.11.2026: "עצב אופן/רשימה/תת רשימה — אופן הוא הבית" · "כל המסלול או חלק ממנו"): הדרך מתחילה
                // באופן — "<אופן>" (הבית, ומה שמעל כל הרשימות שלו) · "<אופן>\<רשימה>" · "<אופן>\<רשימה>\<תת רשימה>"; "תוכנה" —
                // מעל כל האופנים; %נבחרים% — הרשימה שנבחרה על המסך (באופן שעל המסך). ברשימה: arg — הדרך בתוך האופן, cond — האופן.
                boolean program = false;
                c.cond = null;                                                  // רק ברשימה מהדרך — האופן שלה
                c.edit = new java.util.LinkedHashMap<String, String>();
                for (String w : Parse.tokens(rest)) {
                    String look = lookKey(w);
                    if (w.startsWith(SW_MODE_LOOK)) c.edit.put(E_LOOK + Palette.K_MODE, unquote(w.substring(SW_MODE_LOOK.length())));   // מבנה 237
                    else if (w.startsWith(SW_COLOR)) {                         // מבנה 237: /צבע:<תפקיד>=<צבע>
                        String v = w.substring(SW_COLOR.length());
                        int eq = v.lastIndexOf('=');
                        if (eq <= 0) c.error = Words.Verb.usage(SHAPE);
                        else c.edit.put(E_LOOK + Palette.K_COLOR + ": " + v.substring(0, eq).trim(), unquote(v.substring(eq + 1)));
                    } else if (w.startsWith(SW_WORDING)) {                     // מבנה 250: /תווית:"<סוג>"="<נוסח>"
                        String v = w.substring(SW_WORDING.length());
                        int eq = v.indexOf('=');                               // הנוסח — בלי "=" (Design.wordingError)
                        if (eq <= 0) c.error = Words.Verb.usage(SHAPE);
                        else c.edit.put(E_LOOK + Design.K_WORDING + ": " + unquote(v.substring(0, eq).trim()), unquote(v.substring(eq + 1)));
                    } else if (w.startsWith(SW_DESIGN)) c.edit.put(Store.P_DESIGN, unquote(w.substring(SW_DESIGN.length())));
                    else if (look != null && look.endsWith(":")) putText(c.edit, look, w.substring(w.indexOf(':') + 1));   // מבנה 235
                    else if (look != null) c.edit.put(E_LOOK + look, unquote(w.substring(w.indexOf(':') + 1)));
                    else if (w.startsWith("/") || !c.arg.isEmpty() || program) c.error = Words.Verb.usage(SHAPE);
                    else if (unquote(w).equals(PROGRAM_WORD)) program = true;
                    else c.arg = unquote(w);
                }
                boolean pickedShape = Parse.var(Syntax.V_SELECTED).equals(c.arg);   // מהמסך — רק /עיצוב: לרשימה (החלון)
                List<String> way = program || pickedShape ? null : Names.parsePath(c.arg);
                c.kind = program ? K_PROGRAM : pickedShape || way.size() > 1 ? K_LIST : K_MODE;
                if (way != null && way.size() > 1) {                            // מבנה 246: האופן — הראשון בדרך; הרשימה — מה שאחריו
                    c.cond = way.get(0);
                    c.arg = Names.pathText(way.subList(1, way.size()));
                } else if (way != null && way.size() == 1) c.arg = way.get(0);
                if ((c.arg.isEmpty() && !program) || c.edit.isEmpty()
                        || (pickedShape && (!c.kind.equals(K_LIST) || c.edit.size() != 1 || !c.edit.containsKey(Store.P_DESIGN))))
                    c.error = Words.Verb.usage(SHAPE);
            } else if (c.verb.equals(CREATE) && (starts(rest, NOTE_WORD) || starts(rest, TITLE_WORD))) {   // מ0.37
                boolean title = starts(rest, TITLE_WORD);
                c.kind = title ? K_TITLE : K_NOTE;
                String[] nr = nameAndRest(after(rest, title ? TITLE_WORD : NOTE_WORD));
                c.arg = nr[0];
                c.cond = unquote(nr[1]);                                         // הרשימה; ריק — הרשימה שעל המסך (לא מקובץ)
                if (c.arg.isEmpty()) c.error = Words.Verb.usage(c.verb);
            } else if (c.verb.equals(CREATE) && rest.trim().equals(CMD_WORD)) {   // 1.17.0
                c.kind = K_NEW_CMD;
            } else if (c.verb.equals(CREATE) && starts(rest, LIST)) {
                c.kind = c.verb.equals(CREATE) && after(rest, LIST).isEmpty() ? K_NEW_LIST : K_LIST;
                c.arg = unquote(after(rest, LIST));
            } else {
                c.error = Words.Verb.usage(c.verb);
            }
        } else {
            c.error = Words.Verb.usage(OPEN);
        }
        if (c.noOpen && c.error == null && !((c.verb.equals(CREATE) || c.verb.equals(UPDATE) || c.verb.equals(SHAPE))
                && (c.kind.equals(K_LIST) || c.kind.equals(K_SMART))))
            c.error = Words.Verb.NO_OPEN_ONLY;                                  // רק לפועל שכותב רשימה
        if (c.fromBackup && c.error == null && !K_MODE.equals(c.kind)) c.error = Words.Verb.FROM_BACKUP_ONLY;
        return c;
    }

    // ---------- בונים — כך הטפסים כותבים את הפקודות ----------

    static String openScreen(String screen) {
        return OPEN + " " + SCREEN + " " + screen;
    }

    static String openList(List<String> path) {
        return OPEN + " " + LIST + " " + Names.key(path);
    }

    /**
     * מ0.42 (ב8; המשתמש, 12.11.2026: "שיעדכן גם רשימות וכפתורים ועדיף שתהיה הודעה על כך"): רשימה או חכמה ששינתה שם במסד
     * (id: from ← to). השורה — אם היא פונה אליה (פתח / צור רשימה, פתח / צור / עדכן רשימה חכמה, ושורות הרשימות: ידנית "…",
     * חכמה "…", גם כשהיא באמצע הדרך) — חוזרת עם השם החדש; לא פונה — null. "פונה": השם החדש מוביל לאותה רשימה (ולא לאחרת
     * באותו שם). מוחלף רק השם; כל השאר — כמו שנכתב. במקום listMoved של הישן (1.13.1), שלא חובר.
     */
    static String renamed(String line, Store s, String mode, long id, boolean smart, String from, String to) {
        if (line == null || line.trim().isEmpty()) return null;
        if (isVerb(line)) {
            Cmd c = parse(line);
            if (c.error != null || !(c.kind.equals(K_LIST) || c.kind.equals(K_SMART))) return null;
            String n = renamedRef(c.arg, Names.parsePath(c.arg), c.kind.equals(K_SMART), s, mode, id, smart, from, to);
            return n == null ? null : replaceRef(line, c.arg, n);
        }
        ListCmd.Parsed lp = ListCmd.parse(line, new ArrayList<String>());
        if (lp == null || lp.error != null) return null;
        String out = line;
        for (ListCmd.Side x : lp.sides) {
            if ((x.kind != ListCmd.LIST && x.kind != ListCmd.SMART_LIST) || x.raw == null) continue;
            String n = renamedRef(x.raw, Names.parsePath(x.raw), x.kind == ListCmd.SMART_LIST, s, mode, id, smart, from, to);
            String o = n == null ? null : replaceRef(out, x.raw, n);
            if (o != null) out = o;
        }
        return out.equals(line) ? null : out;
    }

    /** הפניה (דרך, ובחכמה — השם בסוף) שאחד מחלקיה הוא השם הישן של הרשימה הזו — עם השם החדש; אחרת null. */
    private static String renamedRef(String raw, List<String> p, boolean refSmart, Store s, String mode, long id, boolean smart,
                                     String from, String to) {
        if (raw == null || raw.indexOf('%') >= 0 || p == null || p.isEmpty()) return null;
        for (int k = 0; k < p.size(); k++) {
            if (!p.get(k).trim().equals(from)) continue;
            boolean name = refSmart && k == p.size() - 1;                       // הקטע האחרון של "חכמה" — שם של חכמה
            if (name != smart) continue;
            List<String> q = new ArrayList<String>(p.subList(0, k + 1));
            long was = refer(s, mode, q, name);                                  // הישנה מובילה לרשימה אחרת — היא לא שלנו
            if (was != 0 && was != id) continue;                                  // (לאותה — אפשרי: רשימה מיובאת נמצאת גם לפי המקור)
            q.set(k, to);
            if (refer(s, mode, q, name) == id) return segment(raw, k, to);
        }
        return null;
    }

    /** לאן מובילה דרך: לרשימה, או (name) לחכמה שבסופה; 0 — לשום מקום. */
    private static long refer(Store s, String mode, List<String> q, boolean name) {
        if (!name) return DbPaths.find(s, mode, q);
        ListCmd.Side x = new ListCmd.Side();
        x.kind = ListCmd.SMART_LIST;
        x.path = q;
        long[] r = DbListCmd.smart(s, mode, x);
        return r == null ? 0 : r[1];
    }

    /** החלק ה־k בדרך (בלי חלקים ריקים, כמו Names.parsePath) — מוחלף; המפרידים נשארים כמו שנכתבו. */
    static String segment(String raw, int k, String to) {
        StringBuilder out = new StringBuilder();
        int seg = 0, start = 0;
        for (int i = 0; i <= raw.length(); i++) {
            if (i < raw.length() && raw.charAt(i) != '/' && raw.charAt(i) != '\\') continue;
            String part = raw.substring(start, i);
            if (part.trim().isEmpty()) out.append(part);
            else if (seg++ != k) out.append(part);
            else {
                int at = part.indexOf(part.trim());
                out.append(part.substring(0, at)).append(to).append(part.substring(at + part.trim().length()));
            }
            if (i < raw.length()) out.append(raw.charAt(i));
            start = i + 1;
        }
        return out.toString();
    }

    /** ההפניה בשורה — במרכאות אם היא במרכאות, אחרת כמו שהיא; לא נמצאה — null. */
    private static String replaceRef(String line, String was, String now) {
        for (String q : new String[]{"\"", "«"}) {
            String close = q.equals("«") ? "»" : q;
            int i = line.indexOf(q + was + close);
            if (i >= 0) return line.substring(0, i + 1) + now + line.substring(i + 1 + was.length());
        }
        int i = line.indexOf(was);
        return i < 0 ? null : line.substring(0, i) + now + line.substring(i + was.length());
    }

    static String openSmart(String name) {
        return OPEN + " " + LIST + " " + SMART_WORD + " " + name;
    }

    static String openFolder(String path) {
        return OPEN + " " + FOLDER + " " + path;
    }

    static String run(String file) {
        return RUN + " " + file;
    }

    static final String HOME_LINE = openScreen(S_HOME), BACK_LINE = BACK;

    /** כפתור של לפני 1.13.0 ("מסך:בית", "רשימה:…", "קובץ:…", "פקודה:…") — כשורת פקודה. */
    static String fromOld(String act) {
        if (act == null) return "";
        String a = act.trim();
        if (a.startsWith(Buttons.SCREEN)) {
            String s = a.substring(Buttons.SCREEN.length()).trim();
            if (s.equals("בית")) return HOME_LINE;                              // תחביר
            if (s.equals("חזרה")) return BACK_LINE;                             // תחביר
            if (s.equals(S_SEARCH)) return openScreen(S_SEARCH);
            if (s.equals(S_COMMANDS)) return openScreen(S_COMMANDS);
            if (s.equals("מנהל קבצים")) return openScreen(S_DISK);              // תחביר
            if (s.equals(S_SETTINGS)) return openScreen(S_SETTINGS);
            return a;
        }
        if (a.startsWith(Buttons.FOLDER)) return openFolder(a.substring(Buttons.FOLDER.length()).trim());
        if (a.startsWith(Buttons.LIST)) return openList(Names.parsePath(a.substring(Buttons.LIST.length()).trim()));
        if (a.startsWith(Buttons.SMART)) return openSmart(a.substring(Buttons.SMART.length()).trim());
        if (a.startsWith(Buttons.BATCH)) return run(a.substring(Buttons.BATCH.length()).trim());
        if (a.startsWith(Buttons.LINE)) return a.substring(Buttons.LINE.length()).trim();
        if (a.startsWith(Buttons.ACT)) {
            String s = a.substring(Buttons.ACT.length()).trim();
            if (s.equals("רשימה חדשה")) return CREATE + " " + LIST;             // תחביר
            if (s.equals("מהכונן")) return ADD + " " + A_DRIVE;                 // תחביר
            if (s.equals("מחיפוש")) return ADD + " " + A_SEARCH;                // תחביר
        }
        return a;
    }

    /** פקודה שהייתה פעולה של מסך במנוע הישן (רשימה חדשה, הוספה מהכונן / מחיפוש) — היום רק במסד (DbVerbs); אחרת — null. */
    static String hostCode(Cmd c) {
        if (c.kind.equals(K_NEW_LIST)) return Buttons.ACT + "רשימה חדשה";       // תחביר
        if (c.kind.equals(K_ADD)) {
            if (c.arg.equals(A_DRIVE)) return Buttons.ACT + "מהכונן";           // תחביר
            if (c.arg.equals(A_SEARCH)) return Buttons.ACT + "מחיפוש";          // תחביר
        }
        return null;
    }

    // ---------- תיאור (לתצוגה המקדימה של קובץ פקודות) ----------

    /** מ0.19: "<סוג>" /מפתח:ערך … ← Target (הסוג והפרמטרים, כמו בכלי שבבית הישן). */
    static Target toolTarget(String arg) {
        List<String> tk = Parse.tokens(arg == null ? "" : arg);
        if (tk.isEmpty()) return null;
        java.util.Map<String, String> m = new java.util.LinkedHashMap<String, String>();
        for (int i = 1; i < tk.size(); i++) {
            String x = tk.get(i);
            int c = x.indexOf(':');
            if (!x.startsWith("/") || c < 2) continue;
            m.put(x.substring(1, c), x.substring(c + 1));
        }
        return Target.of(tk.get(0), m);
    }

    /** מ0.19: השורה של כלי — "פתח כלי "<סוג>" /מפתח:"ערך" …" (הפוך של toolTarget). */
    static String toolLine(String kind, java.util.Map<String, String> params) {
        StringBuilder sb = new StringBuilder(OPEN).append(' ').append(TOOL).append(" \"").append(kind).append('"');
        for (java.util.Map.Entry<String, String> e : params.entrySet())
            sb.append(" /").append(e.getKey()).append(":\"").append(e.getValue().replace("\"", "'")).append('"');
        return sb.toString();
    }

    static String describe(Cmd c) {
        if (c.error != null) return c.error;
        return Words.Verb.atEnd(label(c));
    }

    /** מה הפקודה פותחת, במילים. */
    static String label(Cmd c) {
        if (c.kind.equals(K_SCREEN)) return Words.Verb.SCREEN + c.arg + (c.cond.isEmpty() ? "" : " · " + c.cond)
                + (c.ver.isEmpty() ? "" : " · " + Words.Lab.version(c.ver));
        if (c.kind.equals(K_LIST)) return Words.Verb.LIST + c.arg;
        if (c.kind.equals(K_SMART)) return Words.Verb.SMART + c.arg;
        if (c.kind.equals(K_FOLDER)) return Words.Verb.FOLDER + c.arg;
        if (c.kind.equals(K_FIND)) return Words.Verb.FIND + c.cond;
        if (c.kind.equals(K_BACK)) return Words.Verb.BACK;
        if (c.kind.equals(K_RUN)) return Words.Verb.RUN + new File(c.arg).getName();
        if (c.kind.equals(K_MENU)) return Words.Verb.MENU + c.arg;
        if (c.kind.equals(K_TOOL)) return Words.Verb.TOOL + c.arg;
        if (c.kind.equals(K_NEW_CMD)) return Words.CmdM.NEW;
        if (c.kind.equals(K_MODE)) return Words.Verb.MODE + c.arg;
        return c.verb + " " + c.arg;
    }

    // ---------- משתנים ----------

    /** %פנימי% %כרטיס% %הורדות% %כאן% — כמו בקובץ פקודות. */
    static String withVars(String line, Map<String, String> vars) {
        if (line == null || vars == null || line.indexOf('%') < 0) return line;
        String out = line;
        for (Map.Entry<String, String> e : vars.entrySet())
            if (e.getValue() != null && !e.getValue().startsWith("/\u0000")) out = out.replace("%" + e.getKey() + "%", e.getValue());
        return out;
    }

    // ---------- הנתון החי ----------

    /** הקבצים שפקודת פתיחה מציגה עכשיו (מהאינדקס ומהרשימות) — או null: היא לא מסננת קבצים (מסך, חזור). */
    static List<String> files(Context ctx, Cmd c) {
        if (c == null || c.error != null) return null;
        try {
            Library lib = Library.get(ctx);
            if (c.kind.equals(K_LIST)) return null;                             // מ0.29: רשימה במסד — לא נספרת כאן
            if (c.kind.equals(K_FOLDER)) return lib.filesUnder(c.arg);
            String cond = null;
            if (c.kind.equals(K_FIND)) cond = c.cond;
            else if (c.kind.equals(K_SMART)) {
                SmartLists.Named n = SmartLists.byName(c.arg);
                cond = n != null ? n.cond : c.cond;
            }
            if (cond == null || cond.isEmpty()) return null;
            List<String> out = new ArrayList<String>();
            for (Library.Hit h : lib.list(cond).hits) if (h.rec != null) out.add(h.path());   // מבנה 94
            return out;
        } catch (Throwable t) {
            Log.e("פקודה — נתון חי", t);
            return null;
        }
    }

}
