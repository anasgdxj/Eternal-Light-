PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS content_library (
  id TEXT PRIMARY KEY,
  slot TEXT NOT NULL CHECK (slot IN ('morning', 'midday', 'evening')),
  title TEXT NOT NULL,
  body TEXT NOT NULL,
  source_label TEXT NOT NULL,
  source_url TEXT,
  enabled INTEGER NOT NULL DEFAULT 1 CHECK (enabled IN (0, 1)),
  times_used INTEGER NOT NULL DEFAULT 0,
  last_used TEXT,
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS scheduled_posts (
  id TEXT PRIMARY KEY,
  local_date TEXT NOT NULL,
  slot TEXT NOT NULL CHECK (slot IN ('morning', 'midday', 'evening')),
  title TEXT NOT NULL,
  body TEXT NOT NULL,
  source_label TEXT NOT NULL,
  source_url TEXT,
  status TEXT NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'published', 'skipped')),
  telegram_status TEXT NOT NULL DEFAULT 'not_configured' CHECK (telegram_status IN ('sent', 'failed', 'not_configured')),
  telegram_message_id TEXT,
  created_at TEXT NOT NULL,
  published_at TEXT,
  UNIQUE(local_date, slot)
);

CREATE TABLE IF NOT EXISTS auth_rate_limits (
  ip_hash TEXT PRIMARY KEY,
  attempts INTEGER NOT NULL,
  window_started INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS admin_credentials (
  username TEXT PRIMARY KEY,
  password_salt TEXT NOT NULL,
  password_hash TEXT NOT NULL,
  iterations INTEGER NOT NULL DEFAULT 210000,
  updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS admin_sessions (
  token_hash TEXT PRIMARY KEY,
  expires_at INTEGER NOT NULL,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS delivery_log (
  id TEXT PRIMARY KEY,
  post_id TEXT NOT NULL,
  channel TEXT NOT NULL,
  status TEXT NOT NULL CHECK (status IN ('sent', 'failed', 'not_configured')),
  detail TEXT,
  created_at TEXT NOT NULL,
  FOREIGN KEY(post_id) REFERENCES scheduled_posts(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_posts_created_at ON scheduled_posts(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_posts_status ON scheduled_posts(status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_content_rotation ON content_library(slot, enabled, times_used, last_used);

INSERT OR IGNORE INTO content_library (id, slot, title, body, source_label, source_url) VALUES
('morning-istighfar', 'morning', '🌅 سيد الاستغفار', 'اللَّهُمَّ أَنْتَ رَبِّي لا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي، فَاغْفِرْ لِي؛ فَإِنَّهُ لا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.', 'صحيح البخاري، حديث 6306', 'https://sunnah.com/bukhari:6306'),
('morning-quran-2-152', 'morning', '🤍 آية وتذكير', '﴿فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ﴾', 'سورة البقرة، الآية 152', 'https://quran.com/2/152'),
('morning-dua-general', 'morning', '🤲 دعاء الصباح', 'اللهم اجعل هذا الصباح بداية خير، وافتح لنا فيه أبواب رحمتك، وارزقنا قلبًا ذاكرًا ولسانًا شاكرًا وعملًا صالحًا متقبلًا.\n\nصياغة دعائية عامة، وليست حديثًا نبويًا.', 'دعاء عام غير منسوب إلى السنة', NULL),
('midday-quran-13-28', 'midday', '☀️ سكينة القلب', '﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾', 'سورة الرعد، الآية 28', 'https://quran.com/13/28'),
('midday-quran-2-201', 'midday', '🌿 دعاء جامع', '﴿رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ﴾', 'سورة البقرة، الآية 201', 'https://quran.com/2/201'),
('midday-quran-3-8', 'midday', '📖 من دعاء المؤمنين', '﴿رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِنْ لَدُنْكَ رَحْمَةً إِنَّكَ أَنْتَ الْوَهَّابُ﴾', 'سورة آل عمران، الآية 8', 'https://quran.com/3/8'),
('evening-istighfar', 'evening', '🌙 سيد الاستغفار', 'اللَّهُمَّ أَنْتَ رَبِّي لا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتَ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي، فَاغْفِرْ لِي؛ فَإِنَّهُ لا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.', 'صحيح البخاري، حديث 6306', 'https://sunnah.com/bukhari:6306'),
('evening-quran-14-40', 'evening', '🕊️ دعاء من القرآن', '﴿رَبِّ اجْعَلْنِي مُقِيمَ الصَّلَاةِ وَمِنْ ذُرِّيَّتِي رَبَّنَا وَتَقَبَّلْ دُعَاءِ﴾', 'سورة إبراهيم، الآية 40', 'https://quran.com/14/40'),
('evening-quran-20-25', 'evening', '✨ دعاء انشراح الصدر', '﴿رَبِّ اشْرَحْ لِي صَدْرِي ۝ وَيَسِّرْ لِي أَمْرِي﴾', 'سورة طه، الآيتان 25–26', 'https://quran.com/20/25-26');
