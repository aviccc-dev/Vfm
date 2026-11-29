package com.tikiyot.vfm;

// שער המסד — שלב ראשון (מבנה 6, 13.11.2026): איפה המסדים. לכל אופן עבודה מסד משלו; כאן המקום האחד שיודע איפה הקובץ
// של כל אופן, אילו אופנים יש, איפה קובץ המונה, ואיפה הגיבויים של אופן. עד כאן ישבו ארבעת אלה במסך הפיתוח (DbScreen),
// וכל מי שנזקק למסד — פקודות, הלב, המעקב אחרי הכונן — פנה למסך. אותן פונקציות ואותן שורות; רק המקום חדש.
// השלבים הבאים (claude/mivne-mutza.md, ב1): האופן הנוכחי, ההכנה של אופן, ו"קרא" / "כתוב" במקום אחד.
// אחראי: לדעת איפה. אסור לו: לפתוח מסכים, ולהחליט מה כותבים.

import android.os.Environment;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

final class Db {

    /** מסד לכל אופן עבודה, באחסון הפרטי של התוכנה (לא בתיקייה הגלויה): vfm-m-<אופן>.db. */
    static final String DB_PREFIX = "vfm-m-", DB_SUFFIX = ".db";

    // --- ההקשר (מבנה 7): עד כאן — משתנים של המסך הראשי (Db.currentMode, Db.app) ---

    /** מ0.10: האופן של המסד שעובדים בו עכשיו (המסך האחרון שהוצג) — לפקודות (DbVerbs). */
    static String currentMode;

    /** מ0.12: ההקשר של התוכנה — לפקודות שרצות במסד (מיקום קובץ המסד). */
    static android.content.Context app;

    private Db() { }

    // --- פתיחת המסד של אופן — המקום האחד (מבנה 20): עד כאן נכתבה אותה שורה ב־11 קבצים ---

    /** המסד של האופן, לקריאה בלבד. הסגירה — אצל הקורא. */
    static SqlStore openRead(android.content.Context c, String mode) {
        return SqlStore.openReadOnly(dbFile(c, mode));
    }

    /** קובץ מסד של אופן (מי שעובר על כל האופנים מחזיק את הקובץ), לקריאה בלבד. */
    static SqlStore openRead(File db) {
        return SqlStore.openReadOnly(db);
    }

    /** המסד של האופן, לכתיבה (עם קובץ המונה). הסגירה — אצל הקורא. */
    static SqlStore open(android.content.Context c, String mode) throws java.io.IOException {
        return SqlStore.open(dbFile(c, mode), new IdCounter(counterFile()));
    }

    // --- מבנה 63 (ממצא 41, פתוח 12 בסיכום): מסד שמסך מחזיק פתוח לאורך זמן. עד כאן "בטל אופן" בדק רק את האופן שבמסך הראשי
    //     (currentMode), ומסך המסד שעומד מאחור על אופן אחר נשאר עם מסד שנמחק מתחתיו. ---

    private static final java.util.Map<String, Integer> HELD = new java.util.HashMap<String, Integer>();

    /** מסך המסד: המסד של האופן, לכתיבה, פתוח עד closeHeld. כל עוד הוא פתוח — האופן "בשימוש" (inUse). */
    static SqlStore openHeld(android.content.Context c, String mode) throws java.io.IOException {
        String no = Permit.check(Permit.DB);                                    // מבנה 84
        if (no != null) throw new java.io.IOException(no);
        SqlStore s = open(c, mode);
        hold(mode, 1);
        return s;
    }

    static void closeHeld(SqlStore s, String mode) {
        try {
            s.close();
        } finally {
            hold(mode, -1);
        }
    }

    /** הספירה עצמה (בלי מסד — נבדקת בבדיקות המחשב). */
    static void hold(String mode, int by) {
        if (mode == null) return;
        synchronized (HELD) {
            Integer n = HELD.get(mode);
            int v = (n == null ? 0 : n) + by;
            if (v <= 0) HELD.remove(mode);
            else HELD.put(mode, v);
        }
    }

    /** האם מסך עובד עכשיו על האופן הזה: האופן שבמסך הראשי, או אופן שמסך מחזיק את המסד שלו פתוח. */
    static boolean inUse(String mode) {
        if (mode == null) return false;
        synchronized (HELD) {
            return mode.equals(currentMode) || HELD.containsKey(mode);
        }
    }

    // --- שער המסד, שלב שני (מבנה 33): לא רק פתיחה — פתיחה, פעולה וסגירה, במקום אחד. כל מי שכותב למסד של אופן עובר ב־write;
    //     ההגנות של כולם (תור, גיבוי, עסקה) ייכנסו כאן, ולא בכל קורא. עד כאן נכתבה אותה עטיפה 11 פעמים, כל אחת קצת אחרת. ---

    /** פעולה על מסד פתוח. */
    interface Use<T> {
        T run(SqlStore s) throws Exception;
    }

    /** הגיבוי "לפני הפעולה" נכשל — והפעולה לא רצה. הסיבה — getCause(). */
    static final class BeforeFailed extends Exception {
        BeforeFailed(Throwable cause) {
            super(cause);
        }
    }

    /**
     * כתיבה: המסד של האופן נפתח לכתיבה, הפעולה רצה, והמסד נסגר — תמיד, גם בתקלה.
     * beforeOp — לא null: קודם נשמר גיבוי "לפני <הפעולה>" (Backups.OP_*); נכשל הגיבוי — הפעולה לא רצה, ונזרק BeforeFailed.
     */
    static <T> T write(android.content.Context c, String mode, String beforeOp, Use<T> use) throws Exception {
        // מבנה 84: כל כתיבה למסד שואלת את ההיתר של שכבת הניהול. מבנה 126: בלי היתר — מסורבת (המעבר הסתיים); ביומן נרשם מי ביקש.
        String no = Permit.check(Permit.DB, PERMIT_WRAPPERS);
        if (no != null) throw new java.io.IOException(no);
        SqlStore s = open(c, mode);
        try {
            if (beforeOp != null) {
                try {
                    backupsOf(c, mode).before(s, beforeOp, System.currentTimeMillis());
                } catch (Throwable t) {
                    throw new BeforeFailed(t);
                }
            }
            return use.run(s);
        } finally {
            s.close();
            WRITES.incrementAndGet();                                         // מבנה 301: המסד השתנה (או נוסה) — מה שנשמר ממנו כבר לא בתוקף
        }
    }

    private static final java.util.concurrent.atomic.AtomicLong WRITES = new java.util.concurrent.atomic.AtomicLong();

    /**
     * מבנה 301 (הביקורת אחרי מ0.53, 1 — המשפך: "מה שלא השתנה לא מחושבים שוב"): חותם של המסד של אופן. משתנה בכל כתיבה: דרך השער —
     * המונה; מכל מקום אחר (מסך המסד, תהליך אחר) — הקובץ והיומן שלו (WAL) השתנו. מי ששומר תוצאה של קריאה — שומר איתה את החותם,
     * ומשתמש בה רק כל עוד החותם אותו חותם. זול: ארבע שאלות למערכת הקבצים, בלי לפתוח את המסד.
     */
    static long writes() {
        return WRITES.get();
    }

    static long stamp(android.content.Context c, String mode) {
        File f = dbFile(c, mode), w = new File(f.getPath() + "-wal");
        long h = WRITES.get();
        for (long x : new long[]{f.lastModified(), f.length(), w.lastModified(), w.length()}) h = h * 1000003L + x;
        return h;
    }

    /** מבנה 84: העטיפות שדרכן מגיעים לשער — ביומן של ההיתר נרשם מי שקרא להן. */
    private static final String[] PERMIT_WRAPPERS = {"DbListCmd", "DbVerbsUi", "DbFollow"};

    /** קריאה: המסד של האופן נפתח לקריאה בלבד, הפעולה רצה, והמסד נסגר — תמיד. */
    static <T> T read(android.content.Context c, String mode, Use<T> use) throws Exception {
        SqlStore s = openRead(c, mode);
        try {
            return use.run(s);
        } finally {
            s.close();
        }
    }

    static File dbFile(android.content.Context c, String mode) {
        return c.getDatabasePath(DB_PREFIX + mode + DB_SUFFIX);
    }

    /** האופנים שיש להם מסד כבר. */
    static List<String> dbModes(android.content.Context c) {
        List<String> out = new ArrayList<String>();
        File[] k = dbFile(c, "x").getParentFile().listFiles();
        if (k != null)
            for (File f : k) {
                String n = f.getName();
                if (n.startsWith(DB_PREFIX) && n.endsWith(DB_SUFFIX) && n.length() > DB_PREFIX.length() + DB_SUFFIX.length())
                    out.add(n.substring(DB_PREFIX.length(), n.length() - DB_SUFFIX.length()));
            }
        java.util.Collections.sort(out);
        return out;
    }

    /** קובץ המונה — בתיקיית הנתונים הגלויה, כדי ששחזור המסד מגיבוי ישן לא יחזיר מספר זיהוי. */
    static File counterFile() {
        return new File(new File(Paths.dbData(), Paths.SYSTEM), "מונה-מזהים.txt");  // בכונן (מ0.11.2: dbData — לא זז)
    }

    /** מ0.12: גם לפקודות שרצות במסד (DbListCmd). */
    static Backups backupsOf(android.content.Context c, String m) {
        return new Backups(backupsDir(m), new File(c.getCacheDir(), "mbackup"));
    }

    /** מבנה 59: תיקיית הגיבויים של אופן, בכונן — אחת לכל אופן, לפי שמו. */
    static File backupsDir(String m) {
        return new File(backupsRoot(), m);
    }

    /** התיקייה שבה תיקיות הגיבויים של כל האופנים. */
    static File backupsRoot() {
        return new File(Paths.dbData(), Backups.DIR);
    }

    // --- האופן השמור, ההכנה של אופן, שחזור הדוגמאות, בדיקת המנוע (מבנה 8): עד כאן — במסך הפיתוח (DbScreen) ---

    /** אופן התפריטים ("שמור לתוכנה") — בא עם התוכנה; בבית שלו כל התפריטים (Menus). אינו אופן עבודה. */
    static final String MENUS_MODE = Names.RESERVED_ROOT;
    static final String PREFS = "m", PREF_MODE = "mode";

    /** מ0.29: האופן כשעוד לא נבחר אחד: הראשון שיש לו מסד, ואם אין אף מסד (התקנה חדשה) — הדוגמאות. */
    static String defaultMode(android.content.Context c) {
        for (String m : Db.dbModes(c)) if (!m.equals(MENUS_MODE)) return m;    // מ0.41: אופן התפריטים אינו אופן עבודה
        return DbExamples.MODE;
    }

    /** מ0.23: האופן של המסד בלי מסך פתוח (למשל שיתוף מאפליקציה אחרת): מה שנבחר בפעם הקודמת, ואם אין — הפעיל בישן. */
    static String savedMode(android.content.Context c) {
        String m = c.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).getString(PREF_MODE, "");
        return m.isEmpty() ? defaultMode(c) : m;
    }

    /** מ0.9.1: האופן שנבחר — נזכר גם למסך המסד וגם למראה המוכר. */
    static void saveMode(android.content.Context c, String m) {
        c.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit().putString(PREF_MODE, m).apply();
    }

    /** מבנה 26: systemFiles — מה שנכתב לכונן יחד עם הדוגמאות (קובצי פקודות המערכת והכלים); מוסר אותו מי שמבקש להכין את האופן. */
    static void setup(android.content.Context c, Store store, String mode, Runnable systemFiles) {
        try {
            if (DbPaths.home(store) != 0) return;
            // מבנה 316 (המשתמש, 25.11.2026: "ורק לשם. גם אם אופן שלם נמחק — משחזרים… ומשם יעתיק להיכן שרוצה"): מסד ריק שיש
            // לאופן שלו גיבויים (אבד — למשל התקנה מחדש) — נפתח חדש כמו כל אופן, ונרשם ב־LOST: המסך מציע להחזיר את הגיבוי
            // לרשימה "שחזור". עד כאן: לא מילאו אותו, והציעו להחליף אותו בגיבוי.
            if (store.lists().isEmpty() && store.smarts().isEmpty() && !Db.backupsOf(c, mode).list().isEmpty()) LOST.add(mode);
            if (mode.equals(DbExamples.MODE)) {
                DbExamples.files(DbExamples.asset(c, DbExamples.ASSET_DEMO), systemFiles);
                DbExamples.install(store, DbExamples.asset(c, DbExamples.ASSET), Environment.getExternalStorageDirectory().getAbsolutePath());
            } else DbPaths.ensureHome(store);
        } catch (Throwable t) {
            Log.e("Db.setup", t);
        }
    }

    // --- מבנה 48: יצירת אופן בשם שנשאר לו גיבוי --- (מבנה 316: האופן נפתח חדש; הגיבוי חוזר רק לרשימה "שחזור" — DbRestore)
    // המשתמש (14.11.2026): "להודיע שקיים גיבוי של אופן באותו שם. האם להמשיך את האופן הישן מהגיבוי, או לפתוח בשם אחר."
    // עד כאן: prepare יצר קובץ מסד ריק, setup לא מילא אותו (כדי לא להסתיר את הגיבויים), והמשתמש קיבל "לא נוצר" — על אופן
    // שנוצר. ואופן חדש באותו שם היה מערבב את הגיבויים שלו עם של הישן (תיקיית הגיבויים — לפי שם האופן).

    static final int MODE_NEW = 0, MODE_EXISTS = 1, MODE_HAS_BACKUP = 2;

    /** מה המצב של שם האופן הזה: יש לו מסד · אין מסד ויש גיבויים · אין כלום. זול — רק שמות קבצים. */
    static int modeState(android.content.Context c, String mode) {
        if (dbModes(c).contains(mode)) return MODE_EXISTS;
        return backupsOf(c, mode).list().isEmpty() ? MODE_NEW : MODE_HAS_BACKUP;
    }

    /** הגיבוי האחרון של האופן — לפי השם בלבד (להודעה: "גיבוי מ־…"); null — אין. */
    static Backups.Entry lastBackup(android.content.Context c, String mode) {
        List<Backups.Entry> all = backupsOf(c, mode).list();
        return all.isEmpty() ? null : all.get(0);
    }

    /** מבנה 317: מה מצב המסד של אופן קיים — תקין · יש בו רשימות ואין בית (מבנה 56) · פגום (לא נפתח). קריאה אחת. */
    static final int DB_OK = 0, DB_NO_HOME = 1, DB_DAMAGED = 2;

    static int dbState(android.content.Context c, String mode) {
        try {
            return read(c, mode, new Use<Integer>() {
                @Override public Integer run(SqlStore s) {
                    return DbPaths.home(s) == 0 && !(s.lists().isEmpty() && s.smarts().isEmpty()) ? DB_NO_HOME : DB_OK;
                }
            });
        } catch (SqlStore.Damaged d) {
            return DB_DAMAGED;
        } catch (Throwable t) {
            Log.e("Db.dbState", t);
            return DB_OK;
        }
    }

    /**
     * מבנה 317 (המשתמש, 28.11.2026: "כן" — במסד פגום: הקובץ הפגום נשמר בצד, האופן נפתח ריק, והגיבוי חוזר ל"שחזור"): המסד הפגום
     * נשמר כמו שהוא בתיקיית הגיבויים (keepDamaged), ורק אז יוצא ממקומו. לא נשמר — לא נמחק. מי שקורא — פותח אחר כך אופן חדש (prepare).
     */
    static void setDamagedAside(android.content.Context c, String mode) throws java.io.IOException {
        String no = Permit.check(Permit.DB, PERMIT_WRAPPERS);
        if (no != null) throw new java.io.IOException(no);
        File db = dbFile(c, mode);
        backupsOf(c, mode).keepDamaged(db, System.currentTimeMillis());
        for (String x : new String[]{"", "-wal", "-shm", "-journal"}) new File(db.getPath() + x).delete();
        if (db.isFile()) throw new java.io.IOException("the damaged database could not be removed");
        Log.i("מסד פגום נשמר בצד ויצא ממקומו: " + mode);
    }

    /**
     * מבנה 321: שינוי שם של אופן — המסד (עם קובצי היומן שלו), תיקיית הגיבויים ותיקיית ההגדרות עוברים לשם החדש; הכול או כלום (מה שעבר —
     * חוזר, אם הבא נכשל). מי שקורא בדק: לא פתוח, והשם החדש פנוי. מחזיר null — נעשה; אחרת — מה לא עבר.
     */
    static String renameMode(android.content.Context c, String from, String to) throws java.io.IOException {
        String no = Permit.check(Permit.DB, PERMIT_WRAPPERS);
        if (no != null) throw new java.io.IOException(no);
        File a = dbFile(c, from), b = dbFile(c, to);
        File bkA = backupsDir(from), bkB = backupsDir(to), cfA = Modes.dirOf(from), cfB = Modes.dirOf(to);
        if (!a.isFile()) return a.getName();
        if (b.exists() || bkB.exists() || cfB.exists()) return to;
        try {                                                                   // פתיחה וסגירה — היומן (wal) נכנס לקובץ לפני שהוא זז
            write(c, from, null, new Use<Void>() {
                @Override public Void run(SqlStore s) { return null; }
            });
        } catch (Exception e) {
            throw new java.io.IOException(String.valueOf(e.getMessage()));
        }
        String[] tails = {"", "-wal", "-shm", "-journal"};
        if (!a.renameTo(b)) return a.getName();
        for (int i = 1; i < tails.length; i++) new File(a.getPath() + tails[i]).renameTo(new File(b.getPath() + tails[i]));
        String failed = null;
        boolean bk = false;
        if (bkA.isDirectory() && !(bk = bkA.renameTo(bkB))) failed = bkA.getName();
        if (failed == null && cfA.isDirectory() && !cfA.renameTo(cfB)) failed = Modes.DIR;
        if (failed != null) {                                                   // חוזרים — שום דבר לא נשאר בחצי הדרך
            if (bk) bkB.renameTo(bkA);
            for (String t : tails) new File(b.getPath() + t).renameTo(new File(a.getPath() + t));
            return failed;
        }
        if (from.equals(savedMode(c))) saveMode(c, to);
        Log.i("אופן שינה שם: " + from + " ← " + to);
        return null;
    }

    /** מבנה 316: אופנים שנפתחו חדשים בזמן שנשארו להם גיבויים (setup) — עד שמישהו הציע להחזיר (פעם אחת). */
    private static final java.util.Set<String> LOST = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());

    /** האופן נפתח חדש ונשאר לו גיבוי, ועוד לא הוצע להחזיר אותו? — ומוחק את הרישום. */
    static boolean takeLost(String mode) {
        return LOST.remove(mode);
    }

    /**
     * מבנה 56: אופן שיש במסד שלו רשימות ואין בו בית (שריד של התקלה הישנה, ממצא 27 — במכשיר של המשתמש נשאר כזה אחרי נ0.4,
     * והמסך אמר "אין בית במסד הזה") — הבית נוצר, והרשימות נכנסות אליו. מסד ריק — לא נוגעים (אם יש לו גיבויים, ההצעה לשחזר
     * צריכה להופיע). מחזיר את הבית, או 0.
     */
    static long repairHome(android.content.Context c, String mode) {
        try {
            return write(c, mode, null, new Use<Long>() {
                @Override public Long run(SqlStore s) {
                    return s.lists().isEmpty() && s.smarts().isEmpty() ? 0L : DbPaths.homeWithOrphans(s);
                }
            });
        } catch (Throwable t) {
            Log.e("Db.repairHome", t);
            return 0;
        }
    }

    /** מתי נעשה גיבוי — לתצוגה. */
    static String when(Backups.Entry e) {
        return new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.US).format(new java.util.Date(e.time()));
    }

    /** מ0.29: המסד של האופן קיים ויש בו בית (נוצר אם צריך — setup). מחזיר את הבית; 0 — לא הצליח (אין גישה לקבצים, מסד פגום). */
    static long prepare(android.content.Context c, String mode, Runnable systemFiles) {
        if (!Files.hasAccess(c)) return 0;
        try {
            if (Db.dbFile(c, mode).isFile()) {                                    // קיים — רק קוראים (לא נוגעים במסד שיש בו בית)
                long h = read(c, mode, new Use<Long>() {
                    @Override
                    public Long run(SqlStore s) {
                        return DbPaths.home(s);
                    }
                });
                if (h != 0) return h;
            }
            return write(c, mode, null, new Use<Long>() {
                @Override
                public Long run(SqlStore s) {
                    setup(c, s, mode, systemFiles);
                    return DbPaths.home(s);
                }
            });
        } catch (Throwable t) {
            Log.e("Db.prepare", t);
            return 0;
        }
    }

    /** מ0.29 (באג 1): שחזור הדוגמאות באופן הדוגמאות — גיבוי של המסד לפני, ואז DbExamples.restore. מחזיר הודעה למסך. */
    static String restoreExamples(android.content.Context c, Runnable systemFiles) {
        return restoreExamples(c, systemFiles, new boolean[1]);
    }

    /** מבנה 123: ...ו־failed[0] — האם נכשל (לפקודה "שחזר דוגמאות"). */
    static String restoreExamples(android.content.Context c, Runnable systemFiles, boolean[] failed) {
        failed[0] = true;
        try {
            return write(c, DbExamples.MODE, Backups.OP_RESTORE, new Use<String>() {
                @Override
                public String run(SqlStore s) throws Exception {
                    DbExamples.files(DbExamples.asset(c, DbExamples.ASSET_DEMO), systemFiles);
                    int n = DbExamples.restore(s, DbExamples.asset(c, DbExamples.ASSET), Environment.getExternalStorageDirectory().getAbsolutePath());
                    failed[0] = false;
                    return Words.Db.examplesRestored(n);
                }
            });
        } catch (BeforeFailed b) {
            Log.e("Db.restoreExamples.backup", b.getCause());
            return Words.Db.importBackupFailed(String.valueOf(b.getCause().getMessage()));
        } catch (Throwable t) {
            Log.e("Db.restoreExamples", t);
            return Words.Db.failed(String.valueOf(t.getMessage()));
        }
    }

    /** אותן בדיקות שרצות במחשב (StoreContract), על SQLite האמיתי של המכשיר, במסד זמני נפרד. ok[0] — האם עברו. */
    /**
     * בדיקת המנוע של המסד מול ה־SQLite של המכשיר — על מסדים זמניים בצד. מ0.36: רצה מדוח האבחון (המשתמש, 11.11.2026, על
     * הכפתור "בדיקה מלאה": "כך נפטרנו מעוד כפתור שלא משמש בשוטף").
     */
    static String selfTestText(android.content.Context c, boolean[] ok) {
        final File dir = new File(c.getCacheDir(), "mselftest");
        deleteAll(dir);
        dir.mkdirs();
        long t0 = System.currentTimeMillis();
        try {
            final int[] seq = {0};
            StoreContract.Result r = StoreContract.run(new StoreContract.Opener() {
                @Override
                public Store fresh(File counter) throws Exception {
                    return SqlStore.open(new File(dir, "t" + (seq[0]++) + ".db"), new IdCounter(counter));
                }
            }, dir);
            String persist = SqlStore.persistenceCheck(dir);
            if (persist != null) r.failed.add("persistence: " + persist);
            else r.passed++;
            StoreContract.Result br = BackupContract.run(new File(dir, "backup"));
            r.passed += br.passed;
            for (String f : br.failed) r.failed.add("backup: " + f);
            String info = "?";
            SqlStore s = SqlStore.open(new File(dir, "info.db"), new IdCounter(new File(dir, "info-counter.txt")));
            try {
                info = s.info();
            } finally {
                s.close();
            }
            long ms = System.currentTimeMillis() - t0;
            ok[0] = r.failed.isEmpty();
            return ok[0] ? Words.Db.selfTestOk(r.passed, ms, info) : Words.Db.selfTestBad(r.passed, r.failed, info);
        } catch (Throwable t) {
            Log.e("Db.selfTest", t);
            ok[0] = false;
            return Words.Db.failed(String.valueOf(t));
        } finally {
            deleteAll(dir);
        }
    }

    private static void deleteAll(File f) {
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteAll(k);
        f.delete();
    }
}
