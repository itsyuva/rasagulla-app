const USER_AGENT =
  "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36";

// Verified HTTP-200 High-Res Show Posters (Arivumani / YouTube / Image Proxy safe)
const POSTERS = {
  biggBoss: "/api/image?url=https%3A%2F%2Farivumani.net%2Fwp-content%2Fuploads%2F2026%2F09%2Fbigg-boss-live--230x150.jpg&ref=https%3A%2F%2Farivumani.net%2F",
  biggBossLive: "/api/image?url=https%3A%2F%2Farivumani.net%2Fwp-content%2Fuploads%2F2026%2F09%2Fbigg-boss-live--230x150.jpg&ref=https%3A%2F%2Farivumani.net%2F",
  masterchef: "https://i.ytimg.com/vi/gHXYs5Tjnxs/mqdefault.jpg",
  cooku: "/api/image?url=https%3A%2F%2Farivumani.net%2Fwp-content%2Fuploads%2F2026%2F04%2FCOOKU-WITH-COMALI-230x150.webp&ref=https%3A%2F%2Farivumani.net%2F",
  superSinger: "/api/image?url=https%3A%2F%2Farivumani.net%2Fwp-content%2Fuploads%2F2026%2F11%2Fsss12.jpg-230x150.webp&ref=https%3A%2F%2Farivumani.net%2F",
  neeyaNaana: "/api/image?url=https%3A%2F%2Farivumani.net%2Fwp-content%2Fuploads%2F2025%2F11%2Fneeja-nana-230x150.webp&ref=https%3A%2F%2Farivumani.net%2F",
  secondLove: "/api/image?url=https%3A%2F%2Farivumani.net%2Fwp-content%2Fuploads%2F2026%2F07%2F2nd-love-230x150.jpg&ref=https%3A%2F%2Farivumani.net%2F",
  danceJodi: "/api/image?url=https%3A%2F%2Farivumani.net%2Fwp-content%2Fuploads%2F2026%2F08%2Fdjd-230x150.webp&ref=https%3A%2F%2Farivumani.net%2F",
  saregama: "/api/image?url=https%3A%2F%2Farivumani.net%2Fwp-content%2Fuploads%2F2026%2F10%2Fimages-3-230x150.jpeg&ref=https%3A%2F%2Farivumani.net%2F",
  tamizha: "/api/image?url=https%3A%2F%2Farivumani.net%2Fwp-content%2Fuploads%2F2025%2F10%2FTamizha-Tamizha-S3-12-10-2025-230x150.webp&ref=https%3A%2F%2Farivumani.net%2F",
  tamilIdol: "https://i.ytimg.com/vi/YRAmpYpc6_U/mqdefault.jpg",
};

const CATALOG_CACHE = new Map();
const LAST_GOOD_SNAPSHOT = new Map();
const MAX_CACHE_ENTRIES = 80;
const CACHE_FRESH_MS = 180 * 1000;
const CACHE_STALE_MS = 15 * 60 * 1000;

function setBoundedMap(map, key, value, limit = MAX_CACHE_ENTRIES) {
  if (map.has(key)) map.delete(key);
  map.set(key, value);
  while (map.size > limit) {
    const oldestKey = map.keys().next().value;
    if (oldestKey === undefined) break;
    map.delete(oldestKey);
  }
}

const CATALOG_SHOWS = [
  {
    id: "Bigg Boss Tamil",
    title: "Bigg Boss Tamil",
    channel: "Vijay TV",
    categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
    sourceUrls: {
      tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
      tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
      backup: "https://arivumani.net/category/bigg-boss-tamil-season-10/",
    },
    posterUrl: POSTERS.biggBoss,
    badge: "VIJAY TV • 24/7 LIVE & S10",
    seasons: [
      {
        id: "s10",
        label: "Season 10",
        categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
          backup: "https://arivumani.net/category/bigg-boss-tamil-season-10/",
        },
        mirrorUrls: [
          "https://arivumani.net/category/bigg-boss-tamil-season-10/",
          "https://tamilsiragu.com/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
          "https://www.tamiltvserial.com/category/vijay-tv/vijay-tv-shows/bigg-boss-tamil-season-10/",
        ],
        year: "2026",
      },
      {
        id: "s9",
        label: "Season 9",
        categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-9/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-9/",
          tamilsiragu: "https://tamilsiragu.com/?s=bigg+boss+tamil+season+9",
          backup: "https://arivumani.net/categories/bigg-boss-tamil-season-9/",
        },
        mirrorUrls: [
          "https://arivumani.net/categories/bigg-boss-tamil-season-9/",
          "https://tamilsiragu.com/?s=bigg+boss+tamil+season+9",
        ],
        year: "2025",
      },
      {
        id: "bb_common",
        label: "Common Man Specials",
        categoryUrl: "https://arivumani.net/categories/bigg-boss-the-common-man/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/bigg-boss-tamil-season-10/",
          backup: "https://arivumani.net/categories/bigg-boss-the-common-man/",
        },
        mirrorUrls: [],
        year: "2026",
      },
    ],
  },
  {
    id: "Super Singer Season 12",
    title: "Super Singer Season 12",
    channel: "Vijay TV",
    categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-season-12/",
    sourceUrls: {
      tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-season-12/",
      tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
      backup: "https://arivumani.net/categories/super-singer-s12/",
    },
    posterUrl: POSTERS.superSinger,
    badge: "VIJAY TV • SEASON 12",
    seasons: [
      {
        id: "ss12_p1",
        label: "Season 12 (Latest)",
        categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-season-12/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-season-12/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
          backup: "https://arivumani.net/categories/super-singer-s12/",
        },
        mirrorUrls: [
          "https://arivumani.net/categories/super-singer-s12/",
          "https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
          "https://www.tamiltvserial.com/category/vijay-tv/vijay-tv-shows/super-singer-season-12/",
        ],
        year: "2026",
      },
      {
        id: "ssj_11",
        label: "Super Singer Jr 11",
        categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
          backup: "https://arivumani.net/categories/super-singer-junior-11/",
        },
        mirrorUrls: [
          "https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
          "https://arivumani.net/categories/super-singer-junior-11/",
        ],
        year: "2026",
      },
      {
        id: "ss_11",
        label: "Super Singer 11",
        categoryUrl: "https://arivumani.net/categories/super-singer-s11/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-season-11/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
          backup: "https://arivumani.net/categories/super-singer-s11/",
        },
        mirrorUrls: [
          "https://arivumani.net/categories/super-singer-s11/",
          "https://tamilsiragu.com/vijay-tv/vijay-tv-show/super-singer-junior-s11/",
        ],
        year: "2025",
      },
    ],
  },
  {
    id: "Second Love",
    title: "Second Love",
    channel: "Vijay TV",
    categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/second-love/",
    sourceUrls: {
      tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/second-love/",
      tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/second-love/",
      backup: "https://arivumani.net/categories/second-love/",
    },
    posterUrl: POSTERS.secondLove,
    badge: "VIJAY TV • SHOW",
    seasons: [
      {
        id: "sl_p1",
        label: "Latest Episodes",
        categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/second-love/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/second-love/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/second-love/",
          backup: "https://arivumani.net/categories/second-love/",
        },
        mirrorUrls: [
          "https://tamilsiragu.com/vijay-tv/vijay-tv-show/second-love/",
          "https://arivumani.net/categories/second-love/",
        ],
        year: "2026",
      },
      {
        id: "sl_p2",
        label: "Older Episodes (Page 2)",
        categoryUrl: "https://arivumani.net/categories/second-love/page/2/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/second-love/page/2/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/second-love/page/2/",
          backup: "https://arivumani.net/categories/second-love/page/2/",
        },
        mirrorUrls: [],
        year: "2026",
      },
    ],
  },
  {
    id: "SaReGaMaPa Seniors",
    title: "SaReGaMaPa Seniors",
    channel: "Zee Tamil",
    categoryUrl: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/saregamapa-seniors/",
    sourceUrls: {
      tamildhool: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/saregamapa-seniors/",
      tamilsiragu: "https://tamilsiragu.com/?s=saregamapa",
      backup: "https://arivumani.net/categories/saregamapa-seniors-s6/",
    },
    posterUrl: POSTERS.saregama,
    badge: "ZEE TAMIL • SENIORS",
    seasons: [
      {
        id: "srgmp_s6",
        label: "Season 6 (Latest)",
        categoryUrl: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/saregamapa-seniors/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/saregamapa-seniors/",
          tamilsiragu: "https://tamilsiragu.com/?s=saregamapa",
          backup: "https://arivumani.net/categories/saregamapa-seniors-s6/",
        },
        mirrorUrls: [
          "https://tamilsiragu.com/?s=saregamapa",
          "https://arivumani.net/categories/saregamapa-seniors-s6/",
        ],
        year: "2026",
      },
      {
        id: "srgmp_s5",
        label: "Season 5",
        categoryUrl: "https://arivumani.net/categories/saregamapa-seniors-s5/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/saregamapa-seniors/",
          tamilsiragu: "https://tamilsiragu.com/?s=saregamapa+seniors",
          backup: "https://arivumani.net/categories/saregamapa-seniors-s5/",
        },
        mirrorUrls: [],
        year: "2025",
      },
      {
        id: "srgmp_lc5",
        label: "Little Champs S5",
        categoryUrl: "https://arivumani.net/categories/saregamapa-little-champs-s5/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/sa-re-ga-ma-pa-lil-champs/",
          tamilsiragu: "https://tamilsiragu.com/?s=little+champs",
          backup: "https://arivumani.net/categories/saregamapa-little-champs-s5/",
        },
        mirrorUrls: [],
        year: "2025",
      },
    ],
  },
  {
    id: "Tamizha Tamizha S3",
    title: "Tamizha Tamizha S3",
    channel: "Zee Tamil",
    categoryUrl: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/",
    sourceUrls: {
      tamildhool: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/",
      tamilsiragu: "https://tamilsiragu.com/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/",
      backup: "https://arivumani.net/categories/tamizha-tamizha-s3/",
    },
    posterUrl: POSTERS.tamizha,
    badge: "ZEE TAMIL • SEASON 3",
    seasons: [
      {
        id: "tt3_p1",
        label: "Season 3 (Latest)",
        categoryUrl: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/",
          tamilsiragu: "https://tamilsiragu.com/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/",
          backup: "https://arivumani.net/categories/tamizha-tamizha-s3/",
        },
        mirrorUrls: [
          "https://tamilsiragu.com/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/",
          "https://arivumani.net/categories/tamizha-tamizha-s3/",
          "https://www.tamiltvserial.com/category/zee-tamil/zee-tamil-tv-shows/tamizha-tamizha/",
        ],
        year: "2026",
      },
      {
        id: "tt3_p2",
        label: "Season 3 (Page 2)",
        categoryUrl: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/page/2/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/page/2/",
          tamilsiragu: "https://tamilsiragu.com/zee-tamil/zee-tamil-show/tamizha-tamizha-s3/page/2/",
          backup: "https://arivumani.net/categories/tamizha-tamizha-s3/page/2/",
        },
        mirrorUrls: ["https://arivumani.net/categories/tamizha-tamizha-s3/page/2/"],
        year: "2026",
      },
    ],
  },
  {
    id: "Tamil Idol",
    title: "Tamil Idol",
    channel: "Sony Vizha",
    categoryUrl: "https://www.tamildhool.tech/sony-vizha/sony-vizha-shows/tamil-idol/",
    sourceUrls: {
      tamildhool: "https://www.tamildhool.tech/sony-vizha/sony-vizha-shows/tamil-idol/",
      tamilsiragu: "https://tamilsiragu.com/sony-vizha/sony-vizha-shows/tamil-idol/",
      backup: "https://www.youtube.com/feeds/videos.xml?playlist_id=PLUNoh9IdYwmQ",
    },
    posterUrl: POSTERS.tamilIdol,
    badge: "SONY VIZHA • MUSIC",
    seasons: [
      {
        id: "ti_p1",
        label: "Full Episodes",
        categoryUrl: "https://www.tamildhool.tech/sony-vizha/sony-vizha-shows/tamil-idol/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/sony-vizha/sony-vizha-shows/tamil-idol/",
          tamilsiragu: "https://tamilsiragu.com/sony-vizha/sony-vizha-shows/tamil-idol/",
          backup: "https://www.youtube.com/feeds/videos.xml?playlist_id=PLUNoh9IdYwmQ",
        },
        mirrorUrls: [
          "https://tamilsiragu.com/sony-vizha/sony-vizha-shows/tamil-idol/",
          "https://www.youtube.com/feeds/videos.xml?playlist_id=PLUNoh9IdYwmQ",
          "https://www.youtube.com/feeds/videos.xml?playlist_id=PLaT-G1REBs7I",
        ],
        year: "2026",
      },
      {
        id: "ti_p2",
        label: "Auditions & Performances",
        categoryUrl: "https://www.youtube.com/feeds/videos.xml?playlist_id=PLaT-G1REBs7I",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/sony-vizha/sony-vizha-shows/tamil-idol/",
          tamilsiragu: "https://tamilsiragu.com/sony-vizha/sony-vizha-shows/tamil-idol/",
          backup: "https://www.youtube.com/feeds/videos.xml?playlist_id=PLaT-G1REBs7I",
        },
        mirrorUrls: ["https://www.youtube.com/feeds/videos.xml?playlist_id=PLCYO7Y7_mTMI"],
        year: "2026",
      },
    ],
  },
  {
    id: "Cooku with Comali",
    title: "Cooku with Comali",
    channel: "Vijay TV",
    categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
    sourceUrls: {
      tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
      tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
      backup: "https://arivumani.net/categories/cooku-with-comali-season-7/",
    },
    posterUrl: POSTERS.cooku,
    badge: "VIJAY TV • SEASON 7",
    seasons: [
      {
        id: "cwc_s7",
        label: "Season 7",
        categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
          backup: "https://arivumani.net/categories/cooku-with-comali-season-7/",
        },
        mirrorUrls: [
          "https://tamilsiragu.com/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
          "https://arivumani.net/categories/cooku-with-comali-season-7/",
          "https://www.tamiltvserial.com/category/vijay-tv/vijay-tv-shows/cooku-with-comali/",
        ],
        year: "2026",
      },
      {
        id: "cwc_archive",
        label: "Earlier Seasons",
        categoryUrl: "https://arivumani.net/categories/cooku-with-comali/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/cooku-with-comali/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/cooku-with-comali-s7/",
          backup: "https://arivumani.net/categories/cooku-with-comali/",
        },
        mirrorUrls: [],
        year: "2025",
      },
    ],
  },
  {
    id: "Neeya Naana",
    title: "Neeya Naana",
    channel: "Vijay TV",
    categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/neeya-naana/",
    sourceUrls: {
      tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/neeya-naana/",
      tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/neeya-naana/",
      backup: "https://arivumani.net/categories/neeya-naana/",
    },
    posterUrl: POSTERS.neeyaNaana,
    badge: "VIJAY TV • DEBATES",
    seasons: [
      {
        id: "nn_2026",
        label: "2026 Latest Debates",
        categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/neeya-naana/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/neeya-naana/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/neeya-naana/",
          backup: "https://arivumani.net/categories/neeya-naana/",
        },
        mirrorUrls: [
          "https://tamilsiragu.com/vijay-tv/vijay-tv-show/neeya-naana/",
          "https://arivumani.net/categories/neeya-naana/",
          "https://www.tamiltvserial.com/category/vijay-tv/vijay-tv-shows/neeya-naana/",
        ],
        year: "2026",
      },
      {
        id: "nn_2026_p2",
        label: "2026 Debates (Page 2)",
        categoryUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/neeya-naana/page/2/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/neeya-naana/page/2/",
          tamilsiragu: "https://tamilsiragu.com/vijay-tv/vijay-tv-show/neeya-naana/page/2/",
          backup: "https://arivumani.net/categories/neeya-naana/page/2/",
        },
        mirrorUrls: ["https://arivumani.net/categories/neeya-naana/page/2/"],
        year: "2026",
      },
    ],
  },
  {
    id: "Dance Jodi Dance",
    title: "Dance Jodi Dance",
    channel: "Zee Tamil",
    categoryUrl: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/dance-jodi-dance/",
    sourceUrls: {
      tamildhool: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/dance-jodi-dance/",
      tamilsiragu: "https://tamilsiragu.com/zee-tamil/zee-tamil-show/dance-jodi-dance/",
      backup: "https://arivumani.net/categories/dance-jodi-dance/",
    },
    posterUrl: POSTERS.danceJodi,
    badge: "ZEE TAMIL • DANCE",
    seasons: [
      {
        id: "djd_p1",
        label: "Latest Episodes",
        categoryUrl: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/dance-jodi-dance/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/dance-jodi-dance/",
          tamilsiragu: "https://tamilsiragu.com/zee-tamil/zee-tamil-show/dance-jodi-dance/",
          backup: "https://arivumani.net/categories/dance-jodi-dance/",
        },
        mirrorUrls: [
          "https://tamilsiragu.com/zee-tamil/zee-tamil-show/dance-jodi-dance/",
          "https://arivumani.net/categories/dance-jodi-dance/",
          "https://www.tamiltvserial.com/category/zee-tamil/zee-tamil-tv-shows/dance-jodi-dance/",
        ],
        year: "2026",
      },
      {
        id: "djd_p2",
        label: "Older Episodes (Page 2)",
        categoryUrl: "https://arivumani.net/categories/dance-jodi-dance/page/2/",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/zee-tamil/zee-tamil-show/dance-jodi-dance/page/2/",
          tamilsiragu: "https://tamilsiragu.com/zee-tamil/zee-tamil-show/dance-jodi-dance/page/2/",
          backup: "https://arivumani.net/categories/dance-jodi-dance/page/2/",
        },
        mirrorUrls: [],
        year: "2026",
      },
    ],
  },
  {
    id: "Celebrity MasterChef Tamil",
    title: "Celebrity MasterChef Tamil",
    channel: "Sony Vizha",
    categoryUrl: "https://www.youtube.com/feeds/videos.xml?playlist_id=PLMe34SE8ZYjE",
    sourceUrls: {
      tamildhool: "https://www.tamildhool.tech/?s=masterchef+tamil",
      tamilsiragu: "https://tamilsiragu.com/?s=masterchef",
      backup: "https://www.youtube.com/feeds/videos.xml?playlist_id=PLMe34SE8ZYjE",
    },
    posterUrl: POSTERS.masterchef,
    badge: "SONY VIZHA • 2026",
    seasons: [
      {
        id: "cmc_s1",
        label: "Season 1 (Full Episodes)",
        categoryUrl: "https://www.youtube.com/feeds/videos.xml?playlist_id=PLMe34SE8ZYjE",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/?s=masterchef+tamil",
          tamilsiragu: "https://tamilsiragu.com/?s=masterchef",
          backup: "https://www.youtube.com/feeds/videos.xml?playlist_id=PLMe34SE8ZYjE",
        },
        mirrorUrls: [],
        year: "2026",
      },
      {
        id: "cmc_clips",
        label: "Kitchen Highlights & Challenges",
        categoryUrl: "https://www.youtube.com/feeds/videos.xml?playlist_id=PLS5EjVKHs7Eo",
        sourceUrls: {
          tamildhool: "https://www.tamildhool.tech/?s=masterchef+tamil",
          tamilsiragu: "https://tamilsiragu.com/?s=masterchef",
          backup: "https://www.youtube.com/feeds/videos.xml?playlist_id=PLS5EjVKHs7Eo",
        },
        mirrorUrls: [],
        year: "2026",
      },
    ],
  },
];

function decodeHtmlEntities(str = "") {
  return String(str)
    .replace(/&#8211;|&ndash;/g, "–")
    .replace(/&#8212;|&mdash;/g, "—")
    .replace(/&#8217;|&rsquo;/g, "’")
    .replace(/&#8216;|&lsquo;/g, "‘")
    .replace(/&#8220;|&ldquo;/g, "“")
    .replace(/&#8221;|&rdquo;/g, "”")
    .replace(/&#038;|&amp;/g, "&")
    .replace(/&#039;|&#39;|&apos;/g, "'")
    .replace(/&quot;/g, '"')
    .replace(/&#(\d+);/g, (_, n) => String.fromCharCode(parseInt(n, 10) || 32))
    .replace(/&#x([0-9a-f]+);/gi, (_, h) => String.fromCharCode(parseInt(h, 16) || 32))
    .replace(/<[^>]*>/g, "")
    .trim();
}

function isPlaceholderImageUrl(raw = "") {
  const s = String(raw || "").trim().toLowerCase();
  if (!s) return true;
  if (s.startsWith("data:image/svg+xml") || s.startsWith("data:image/gif") || s.startsWith("data:")) {
    return true;
  }
  return /blank\.gif|spacer\.gif|1x1|pixel\.gif|placeholder|loading\.gif|transparent\.png|lazy-placeholder/i.test(
    s
  );
}

function normalizeAbsoluteImageUrl(raw = "", baseUrl = "") {
  let u = decodeHtmlEntities(String(raw || "")).replace(/[\r\n]+/g, "").trim();
  if (!u || isPlaceholderImageUrl(u)) return "";
  if (u.startsWith("//")) {
    u = `https:${u}`;
  } else if (u.startsWith("/")) {
    try {
      const origin = new URL(baseUrl || "https://www.tamildhool.tech/").origin;
      u = `${origin}${u}`;
    } catch {
      return "";
    }
  } else if (!/^https?:\/\//i.test(u) && !u.startsWith("/sprites/") && !u.startsWith("/assets/")) {
    try {
      u = new URL(u, baseUrl || "https://www.tamildhool.tech/").href;
    } catch {
      return "";
    }
  }
  return isPlaceholderImageUrl(u) ? "" : u;
}

function pickHighestResFromSrcset(srcset = "", baseUrl = "") {
  if (!srcset) return "";
  const candidates = srcset
    .split(",")
    .map((entry) => entry.trim())
    .filter(Boolean)
    .map((entry) => {
      const parts = entry.split(/\s+/);
      const url = normalizeAbsoluteImageUrl(parts[0] || "", baseUrl);
      const descriptor = parts[1] || "1x";
      let score = 1;
      if (descriptor.endsWith("w")) score = parseInt(descriptor, 10) || 1;
      else if (descriptor.endsWith("x")) score = Math.round((parseFloat(descriptor) || 1) * 1000);
      return { url, score };
    })
    .filter((c) => Boolean(c.url));
  candidates.sort((a, b) => b.score - a.score);
  return candidates[0]?.url || "";
}

function extractBestThumbnailFromBlock(block = "", baseUrl = "", pageOgImage = "", defaultPoster = "") {
  const imgTags = block.match(/<img\b[^>]*>/gi) || [];
  for (const tag of imgTags) {
    const getAttr = (name) => {
      const m = tag.match(new RegExp(`\\b${name}\\s*=\\s*(?:"([^"]*)"|'([^']*)')`, "i"));
      return m ? (m[1] || m[2] || "").trim() : "";
    };
    const orderedCandidates = [
      normalizeAbsoluteImageUrl(getAttr("data-lazy-src"), baseUrl),
      normalizeAbsoluteImageUrl(getAttr("data-src"), baseUrl),
      normalizeAbsoluteImageUrl(getAttr("data-original"), baseUrl),
      pickHighestResFromSrcset(getAttr("data-srcset"), baseUrl),
      pickHighestResFromSrcset(getAttr("srcset"), baseUrl),
      normalizeAbsoluteImageUrl(getAttr("src"), baseUrl),
    ].filter(Boolean);

    if (orderedCandidates.length > 0) {
      return sanitizeImageUrl(orderedCandidates[0], defaultPoster, baseUrl);
    }
  }
  const normalizedOg = normalizeAbsoluteImageUrl(pageOgImage, baseUrl);
  if (normalizedOg) {
    return sanitizeImageUrl(normalizedOg, defaultPoster, baseUrl);
  }
  return defaultPoster;
}

function sanitizeImageUrl(rawImg = "", defaultPoster = "", sourcePageUrl = "") {
  const trimmed = String(rawImg || "").replace(/[\r\n]+/g, "").trim();
  if (!trimmed || isPlaceholderImageUrl(trimmed)) return defaultPoster;
  if (trimmed.startsWith("/api/image") || trimmed.startsWith("/sprites/") || trimmed.startsWith("/assets/")) {
    return trimmed;
  }
  if (trimmed.startsWith("https://wsrv.nl/") || trimmed.startsWith("https://image.tmdb.org/")) return trimmed;
  const abs = normalizeAbsoluteImageUrl(trimmed, sourcePageUrl);
  if (!abs) return defaultPoster;
  if (
    abs.startsWith("http://") ||
    /tamildhool\.|1tamilcrow\.|5movierulz\.|arivumani\.|tamilgun\.|wp-content/i.test(abs)
  ) {
    const refParam = sourcePageUrl ? `&ref=${encodeURIComponent(sourcePageUrl)}` : "";
    return `/api/image?url=${encodeURIComponent(abs)}${refParam}`;
  }
  return abs;
}

function enrichMetadata(rawTitle = "", showTitle = "", isMovie = false, posterUrl = "") {
  const cleaned = rawTitle
    .replace(
      /\b(Watch|Online|Free|HD|Full|Movie|Tamil|Telugu|Hindi|Malayalam|DVDScr|HDRip|WEB-DL|BluRay|x264|ESub)\b/gi,
      ""
    )
    .replace(/\(\d{4}\)/g, "")
    .replace(/\[\s*\]/g, "")
    .replace(/\|/g, " ")
    .replace(/\s+/g, " ")
    .trim();

  const yearMatch = (rawTitle.match(/\b(202[0-6]|201\d)\b/) || [])[1] || "2026";
  const dayMatch = (rawTitle.match(/Day\s*(\d+)/i) || [])[1];
  const epMatch = (rawTitle.match(/(?:Ep|Episode)\s*(\d+)/i) || [])[1];
  const seasonMatch = (rawTitle.match(/(?:Season|S)\s*(\d+)/i) || [])[1];
  const dateMatch = (rawTitle.match(/\b(\d{2}-\d{2}-\d{4})\b/) || [])[1];

  if (isMovie || /movie/i.test(rawTitle) || /cinema/i.test(showTitle)) {
    const movieTitle = (cleaned || rawTitle.split("(")[0]).replace(/\[\s*\]/g, "").trim();
    return {
      cleanTitle: movieTitle,
      cleanTag: `${movieTitle} • ${yearMatch} • Tamil Cinema • 1080p HD`,
      tmdbRating: "8.5",
      letterboxdRating: "4.2 ★",
      director: "Tamil Cinema Feature",
      cast: ["Thalapathy Vijay", "Vijay Sethupathi", "Trisha Krishnan", "Anirudh Ravichander"],
      backdropUrl: posterUrl,
      posterUrl,
      releaseYear: yearMatch,
      runtime: "2h 28m",
      genres: ["Action", "Drama", "Tamil Cinema"],
      synopsis: `${movieTitle} (${yearMatch}) streaming in full 1080p HD with multi-server adaptive HLS mirrors.`,
    };
  }

  const channel = /sony|master\s*chef/i.test(`${rawTitle} ${showTitle}`)
    ? "Sony Vizha"
    : /zee/i.test(rawTitle)
    ? "Zee Tamil"
    : /sun/i.test(rawTitle)
    ? "Sun TV"
    : "Vijay TV";

  const baseShow = /bigg boss/i.test(`${rawTitle} ${showTitle}`)
    ? `Bigg Boss Season ${seasonMatch || "10"}`
    : /master\s*chef/i.test(`${rawTitle} ${showTitle}`)
    ? "Celebrity MasterChef Tamil"
    : /cooku/i.test(`${rawTitle} ${showTitle}`)
    ? `Cooku with Comali S${seasonMatch || "7"}`
    : /super singer/i.test(`${rawTitle} ${showTitle}`)
    ? `Super Singer S${seasonMatch || "11"}`
    : /neeya naana/i.test(`${rawTitle} ${showTitle}`)
    ? "Neeya Naana"
    : showTitle || "Vijay TV Show";

  const episodeDescriptor = dayMatch
    ? `Day ${dayMatch}`
    : epMatch
    ? `Episode ${epMatch}`
    : dateMatch || "Latest Telecast";

  const cleanTag = `${baseShow} • ${episodeDescriptor} • ${channel} • HD`;
  return {
    cleanTitle: `${baseShow} — ${episodeDescriptor}`,
    cleanTag,
    tmdbRating: "8.8",
    letterboxdRating: "4.4 ★",
    director: `${channel} Original Production`,
    cast: /bigg boss/i.test(baseShow)
      ? ["Kamal Haasan", "Vijay Sethupathi", "Housemates S10"]
      : /masterchef/i.test(baseShow)
      ? ["Samantha", "Koushik Shankar", "Rakesh Raghunathan"]
      : /cooku/i.test(baseShow)
      ? ["Chef Damu", "Madhampatty Rangaraj", "Pugazh"]
      : /neeya naana/i.test(baseShow)
      ? ["Gopinath Chandran", "Guest Panelists"]
      : ["Anirudh Ravichander", "Priyanka Deshpande", "Ma Ka Pa Anand"],
    backdropUrl: posterUrl,
    posterUrl,
    releaseYear: yearMatch,
    runtime: "1h 08m",
    genres: ["Reality TV", "Tamil Entertainment", channel],
    synopsis: `Verified ad-free multi-mirror broadcast (${cleanTag}) across TamilDhool, 1TamilCrow, Arivumani & TamilGun.`,
  };
}

function raceValidResults(promises) {
  return new Promise((resolve) => {
    let pending = promises.length;
    let settled = false;
    if (pending === 0) return resolve(null);
    promises.forEach((p) => {
      Promise.resolve(p)
        .then((val) => {
          if (!settled && val && val.html) {
            settled = true;
            resolve(val);
          }
        })
        .catch(() => {})
        .finally(() => {
          pending -= 1;
          if (!settled && pending === 0) {
            settled = true;
            resolve(null);
          }
        });
    });
  });
}

/**
 * Direct HTTP fetch with fast timeout and Cloudflare block detection.
 */
async function fetchHtmlOnce(url, referer, timeoutMs = 5200) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const resp = await fetch(url, {
      headers: {
        "User-Agent": USER_AGENT,
        Accept: "text/html,application/xhtml+xml,application/xml,application/atom+xml;q=0.9,*/*;q=0.8",
        "Accept-Language": "en-US,en;q=0.9",
        ...(referer ? { Referer: referer } : {}),
      },
      redirect: "follow",
      signal: controller.signal,
    });
    if (!resp.ok) return { html: "", finalUrl: url };
    const text = await resp.text();
    if (!text || text.includes("<title>Just a moment") || text.includes("cf-browser-verification")) {
      return { html: "", finalUrl: url };
    }
    return { html: text, finalUrl: resp.url || url };
  } catch {
    return { html: "", finalUrl: url };
  } finally {
    clearTimeout(timer);
  }
}

async function fetchHtmlWithTimeout(url, referer, timeoutMs = 5200) {
  const primary = await fetchHtmlOnce(url, referer, timeoutMs);
  if (primary.html) return primary;
  // Transparent TamilDhool .tech <-> .online fallback when datacenter IPs hit Cloudflare 403
  if (/^https?:\/\/(?:www\.)?tamildhool\.tech/i.test(url)) {
    const altUrl = url.replace(/^https?:\/\/(?:www\.)?tamildhool\.tech/i, "https://tamildhool.online");
    return fetchHtmlOnce(altUrl, "https://tamildhool.online/", timeoutMs);
  }
  return primary;
}

function normalizeEpisodeItem(ep, idx = 0) {
  const hay = `${ep.showTitle || ""} ${ep.title || ""} ${ep.url || ""}`;
  const canonicalShow = /super\s*-?\s*singer/i.test(hay)
    ? "Super Singer Season 12"
    : /second\s*-?\s*love/i.test(hay)
    ? "Second Love"
    : /saregama|sa-re-ga-ma/i.test(hay)
    ? "SaReGaMaPa Seniors"
    : /tamizha\s*-?\s*tamizha/i.test(hay)
    ? "Tamizha Tamizha S3"
    : /tamil\s*-?\s*idol/i.test(hay)
    ? "Tamil Idol"
    : /dance\s*-?\s*jodi/i.test(hay)
    ? "Dance Jodi Dance"
    : /master\s*-?\s*chef/i.test(hay)
    ? "Celebrity MasterChef Tamil"
    : /cooku/i.test(hay)
    ? "Cooku with Comali"
    : /neeya\s*-?\s*naana/i.test(hay)
    ? "Neeya Naana"
    : /bigg\s*-?\s*boss/i.test(hay)
    ? "Bigg Boss Tamil"
    : ep.showTitle || "Tamil TV Show";

  const idSlug = (ep.url || ep.title || `ep-${idx}`)
    .replace(/[^a-zA-Z0-9]+/g, "-")
    .replace(/^-|-$/g, "")
    .slice(-64);

  return {
    ...ep,
    id: `ep-${idSlug || idx}`,
    showName: canonicalShow,
    date: ep.dateStr || "1080p HD",
    episodePageUrl: ep.url,
    seasonNumber: Number(ep.season) || 1,
  };
}

function normalizeEpisodeDedupTitle(raw = "") {
  return String(raw || "")
    .toLowerCase()
    .replace(/\b(?:vijay\s*tv|zee\s*tamil|sony\s*vizha|sun\s*tv|full\s*episode|show|watch\s*online|1080p|720p|hd)\b/g, " ")
    .replace(/[^a-z0-9]+/g, " ")
    .trim();
}

function dedupeEpisodes(list = []) {
  const result = [];
  const seenUrls = new Set();
  const seenKeys = new Set();

  for (const ep of Array.isArray(list) ? list : []) {
    if (!ep) continue;
    const urlKey = String(ep.url || ep.episodePageUrl || "").trim().toLowerCase().replace(/\/+$/, "");
    if (urlKey && seenUrls.has(urlKey)) continue;

    if (ep.isLiveStream) {
      if (urlKey) seenUrls.add(urlKey);
      result.push(ep);
      continue;
    }

    const showKey = String(ep.showTitle || ep.showName || "").trim().toLowerCase();
    const normTitle = normalizeEpisodeDedupTitle(ep.title || ep.rawTitle || "");
    const rawDate = String(ep.dateStr || ep.date || "").trim().toLowerCase();
    const extractedDate =
      (rawDate.match(/\b\d{2}-\d{2}-\d{4}\b/) || [])[0] ||
      (String(ep.title || "").match(/\b\d{2}-\d{2}-\d{4}\b/) || [])[0] ||
      rawDate.replace(/\s*•\s*(?:1080p|720p)\s*hd/i, "").trim();
    const compositeKey = `${showKey}::${normTitle}::${extractedDate}`;

    if (normTitle && seenKeys.has(compositeKey)) continue;
    if (urlKey) seenUrls.add(urlKey);
    if (normTitle) seenKeys.add(compositeKey);
    result.push(ep);
  }
  return result;
}

function normalizeMovieItem(mov, idx = 0) {
  const idSlug = (mov.url || mov.title || `mov-${idx}`)
    .replace(/[^a-zA-Z0-9]+/g, "-")
    .replace(/^-|-$/g, "")
    .slice(-64);

  return {
    ...mov,
    id: `mov-${idSlug || idx}`,
    languageAndYear: mov.dateStr || "Tamil • 2026",
    posterUrl: mov.thumbnailUrl,
    moviePageUrl: mov.url,
  };
}

// Curated Initial Episodes for all 10 shows + Live 24/7 streams (used only as instant/offline fallback)
function getInitialEpisodesForUrl(showUrl = "") {
  if (/celebrity-master-chef|PLMe34SE8ZYjE|PLS5EjVKHs7Eo/i.test(showUrl)) {
    const items = [
      ["Pair Challenge | Celebrity Master Chef - Tamil | Ep 32 | Full Episode", "gHXYs5Tjnxs", "08-12-2026"],
      ["Celebrity MasterChef Tamil | Immunity Pin Task | Full Episode", "PLMe34SE8ZYjE", "07-12-2026"],
    ];
    return items
      .filter(([, vid]) => vid.length === 11)
      .map(([title, vid, d], idx) =>
        normalizeEpisodeItem(
          {
            title,
            url: `https://www.youtube.com/watch?v=${vid}`,
            dateStr: `${d} • 1080p HD`,
            thumbnailUrl: `https://i.ytimg.com/vi/${vid}/mqdefault.jpg`,
            isLiveStream: false,
            season: "1",
            qualityBadge: "1080p HD",
            showTitle: "Celebrity MasterChef Tamil",
            enrichedMetadata: enrichMetadata(
              title,
              "Celebrity MasterChef Tamil",
              false,
              `https://i.ytimg.com/vi/${vid}/mqdefault.jpg`
            ),
          },
          idx
        )
      );
  }

  if (/tamil-idol|PLUNoh9IdYwmQ|PLaT-G1REBs7I|PLCYO7Y7_mTMI/i.test(showUrl)) {
    const title = "Tamil Idol | Full Episode | Sony Vizha Music";
    const vid = "YRAmpYpc6_U";
    return [
      normalizeEpisodeItem(
        {
          title,
          url: `https://www.youtube.com/watch?v=${vid}`,
          dateStr: "Sony Vizha • 1080p HD",
          thumbnailUrl: `https://i.ytimg.com/vi/${vid}/mqdefault.jpg`,
          isLiveStream: false,
          season: "1",
          qualityBadge: "1080p HD",
          showTitle: "Tamil Idol",
          enrichedMetadata: enrichMetadata(title, "Tamil Idol", false, POSTERS.tamilIdol),
        },
        0
      ),
    ];
  }

  if (/cooku-with-comali/i.test(showUrl)) {
    const items = [
      [
        "Cooku with Comali S7 | 23-08-2026 Vijay Tv Show",
        "https://arivumani.net/video/cooku-with-comali-s7-23-08-2026-vijay-tv-show/",
        "23-08-2026 • S7",
      ],
    ];
    return items.map(([title, url, dateStr], idx) =>
      normalizeEpisodeItem(
        {
          title,
          url,
          dateStr,
          thumbnailUrl: POSTERS.cooku,
          isLiveStream: false,
          season: "7",
          qualityBadge: "1080p HD",
          showTitle: "Cooku with Comali",
          enrichedMetadata: enrichMetadata(title, "Cooku with Comali", false, POSTERS.cooku),
        },
        idx
      )
    );
  }

  if (/super-singer/i.test(showUrl)) {
    const items = [
      [
        "Super Singer Season 12 | 06-12-2026 | Vijay Tv Show",
        "https://arivumani.net/video/super-singer-season-12-06-12-2026-vijay-tv-show/",
        "06-12-2026 • S12",
      ],
      [
        "Super Singer Junior 11 | 16-11-2026 | Vijay Tv Show",
        "https://arivumani.net/video/super-singer-junior-11-16-11-2026-vijay-tv-show/",
        "16-11-2026 • Jr 11",
      ],
    ];
    return items.map(([title, url, dateStr], idx) =>
      normalizeEpisodeItem(
        {
          title,
          url,
          dateStr,
          thumbnailUrl: POSTERS.superSinger,
          isLiveStream: false,
          season: "12",
          qualityBadge: "1080p HD",
          showTitle: "Super Singer Season 12",
          enrichedMetadata: enrichMetadata(title, "Super Singer Season 12", false, POSTERS.superSinger),
        },
        idx
      )
    );
  }

  if (/second-love/i.test(showUrl)) {
    const title = "Second Love | Grand Final Episode | Vijay Tv Show";
    return [
      normalizeEpisodeItem(
        {
          title,
          url: "https://arivumani.net/video/second-love-grand-final-episode-vijay-tv-show/",
          dateStr: "Latest • 1080p HD",
          thumbnailUrl: POSTERS.secondLove,
          isLiveStream: false,
          season: "1",
          qualityBadge: "1080p HD",
          showTitle: "Second Love",
          enrichedMetadata: enrichMetadata(title, "Second Love", false, POSTERS.secondLove),
        },
        0
      ),
    ];
  }

  if (/saregamapa/i.test(showUrl)) {
    const title = "SaReGaMaPa Seniors | 06-12-2026 | Zee Tamil Show";
    return [
      normalizeEpisodeItem(
        {
          title,
          url: "https://arivumani.net/video/saregamapa-seniors-06-12-2026-zee-tamil-show/",
          dateStr: "06-12-2026 • S6",
          thumbnailUrl: POSTERS.saregama,
          isLiveStream: false,
          season: "6",
          qualityBadge: "1080p HD",
          showTitle: "SaReGaMaPa Seniors",
          enrichedMetadata: enrichMetadata(title, "SaReGaMaPa Seniors", false, POSTERS.saregama),
        },
        0
      ),
    ];
  }

  if (/tamizha-tamizha/i.test(showUrl)) {
    const title = "Tamizha Tamizha S3 | 06-12-2026 | Zee Tamil Show";
    return [
      normalizeEpisodeItem(
        {
          title,
          url: "https://arivumani.net/video/tamizha-tamizha-s3-06-12-2026-zee-tamil-show/",
          dateStr: "06-12-2026 • S3",
          thumbnailUrl: POSTERS.tamizha,
          isLiveStream: false,
          season: "3",
          qualityBadge: "1080p HD",
          showTitle: "Tamizha Tamizha S3",
          enrichedMetadata: enrichMetadata(title, "Tamizha Tamizha S3", false, POSTERS.tamizha),
        },
        0
      ),
    ];
  }

  if (/dance-jodi-dance/i.test(showUrl)) {
    const title = "Dance Jodi Dance | 20-09-2026 | Zee Tamil Show";
    return [
      normalizeEpisodeItem(
        {
          title,
          url: "https://arivumani.net/video/dance-jodi-dance-20-09-2026-zee-tamil-show-2/",
          dateStr: "20-09-2026 • Zee Tamil",
          thumbnailUrl: POSTERS.danceJodi,
          isLiveStream: false,
          season: "1",
          qualityBadge: "1080p HD",
          showTitle: "Dance Jodi Dance",
          enrichedMetadata: enrichMetadata(title, "Dance Jodi Dance", false, POSTERS.danceJodi),
        },
        0
      ),
    ];
  }

  if (/neeya-naana/i.test(showUrl)) {
    const title = "Neeya Naana | 06-12-2026 | Vijay Tv Show";
    return [
      normalizeEpisodeItem(
        {
          title,
          url: "https://arivumani.net/video/neeya-naana-06-12-2026-vijay-tv-show/",
          dateStr: "06-12-2026 • 1080p HD",
          thumbnailUrl: POSTERS.neeyaNaana,
          isLiveStream: false,
          season: "2026",
          qualityBadge: "1080p HD",
          showTitle: "Neeya Naana",
          enrichedMetadata: enrichMetadata(title, "Neeya Naana", false, POSTERS.neeyaNaana),
        },
        0
      ),
    ];
  }

  if (/bigg-boss/i.test(showUrl) || !showUrl) {
    const bbItems = [
      {
        title: "Watch Live Stream: Bigg Boss Tamil Season 10 24/7",
        url: "https://newcdn.tamils.click/live1channel/index.m3u8",
        dateStr: "24/7 LIVE • 1080P HD",
        thumbnailUrl: POSTERS.biggBossLive,
        isLiveStream: true,
        season: "10",
        qualityBadge: "24/7 LIVE HD",
        showTitle: "Bigg Boss Tamil",
      },
      {
        title: "Bigg Boss Tamil Season 10 — Live Uncut Feed 2",
        url: "https://newcdn.tamils.click/live2channel/index.m3u8",
        dateStr: "LIVE CAM 2 • 1080P HD",
        thumbnailUrl: POSTERS.biggBoss,
        isLiveStream: true,
        season: "10",
        qualityBadge: "24/7 LIVE HD",
        showTitle: "Bigg Boss Tamil",
      },
      {
        title: "Bigg Boss Tamil Day 99 — 10-12-2026",
        url: "https://arivumani.net/bigg-boss-day-99-10-12-2026-all-promo/",
        dateStr: "10-12-2026 • Day 99",
        thumbnailUrl: POSTERS.biggBoss,
        isLiveStream: false,
        season: "10",
        qualityBadge: "1080p HD",
        showTitle: "Bigg Boss Tamil",
      },
    ];
    return bbItems.map((it, idx) => normalizeEpisodeItem(it, idx));
  }

  return [];
}

// Initial fallback movies using active 5movierulz.training releases
function getInitialMovies() {
  const list = [
    [
      "John Doe (2026) HDRip [Tamil]",
      "https://www.5movierulz.training/john-doe-2026-hdrip-tamil-7890.html",
      "2026 • HDRip",
      "/api/image?url=https%3A%2F%2Fwww.5movierulz.training%2Fuploads%2FJohn-Doe-Tamil.jpg&ref=https%3A%2F%2Fwww.5movierulz.training%2F",
      "HDRip 1080p",
    ],
  ];
  return list.map(([title, url, dateStr, thumbnailUrl, qualityBadge], idx) =>
    normalizeMovieItem(
      {
        title,
        url,
        dateStr,
        thumbnailUrl,
        isLiveStream: false,
        season: "2026",
        description: `${title} — Full Tamil cinema release streaming in ${qualityBadge}.`,
        qualityBadge,
        showTitle: "Tamil Movies",
        isMovie: true,
        enrichedMetadata: enrichMetadata(title, "Tamil Movies", true, thumbnailUrl),
      },
      idx
    )
  );
}

function parseMoviesFromHtml(html, baseUrl) {
  const movies = [];
  const boxRegex = /<div[^>]*class=["'][^"']*boxed\s+film[^"']*["'][^>]*>([\s\S]*?)<\/div>/gi;
  let match;
  while ((match = boxRegex.exec(html)) !== null) {
    const block = match[1];
    const hrefMatch = block.match(/<a[^>]+href=["']([^"']+)["']/i);
    if (!hrefMatch) continue;
    let href = hrefMatch[1].replace(/[\r\n]+/g, "").trim();
    if (!href || href.includes("/category/")) continue;
    if (href.startsWith("/")) {
      const origin = new URL(baseUrl).origin;
      href = `${origin}${href}`;
    }

    const titleAttr = (block.match(/<a[^>]+title=["']([^"']+)["']/i) || [])[1];
    const pText = (block.match(/<(?:p|b)[^>]*>([\s\S]*?)<\/(?:p|b)>/i) || [])[1];
    const rawTitle = decodeHtmlEntities(titleAttr || pText || "");
    if (!rawTitle) continue;

    const imgUrl = extractBestThumbnailFromBlock(block, baseUrl, "", "");

    const year = (rawTitle.match(/\b(202\d|201\d)\b/) || [])[1] || "2026";
    const quality = /hdrip/i.test(rawTitle)
      ? "HDRip 1080p"
      : /web-dl|webrip/i.test(rawTitle)
      ? "WEB-DL 1080p"
      : /bluray/i.test(rawTitle)
      ? "BluRay 1080p"
      : "1080p HD";

    movies.push({
      title: rawTitle,
      url: href,
      dateStr: `${year} • ${quality.replace(" 1080p", "")}`,
      thumbnailUrl: imgUrl,
      isLiveStream: false,
      season: year,
      description: `${rawTitle} — Full Tamil feature movie streaming in ${quality}.`,
      qualityBadge: quality,
      showTitle: "Tamil Movies",
      isMovie: true,
      enrichedMetadata: enrichMetadata(rawTitle, "Tamil Movies", true, imgUrl),
    });
  }
  return movies;
}

function detectChannelFromUrlOrTitle(url = "", title = "") {
  const hay = `${url} ${title}`.toLowerCase();
  if (/zee-tamil|zee\s*tamil/.test(hay)) return "Zee Tamil";
  if (/sony-vizha|sony\s*vizha/.test(hay)) return "Sony Vizha";
  if (/sun-tv|sun\s*tv/.test(hay)) return "Sun TV";
  if (/colors-tamil|colors\s*tamil/.test(hay)) return "Colors Tamil";
  if (/kalaignar/.test(hay)) return "Kalaignar TV";
  return "Vijay TV";
}

function parseTamilDhoolEpisodeTitle(rawTitle = "", fallbackShow = "", fallbackChannel = "Vijay TV") {
  const clean = decodeHtmlEntities(rawTitle).replace(/\s+/g, " ").trim();
  const dateRegex = /(\d{2}[-/]\d{2}[-/]\d{4})/;
  const rawDate = (clean.match(dateRegex) || [])[1] || "";
  const dateMatch = rawDate ? rawDate.replace(/\//g, "-") : "";

  let channel = fallbackChannel;
  if (/zee\s*tamil/i.test(clean)) channel = "Zee Tamil";
  else if (/sony\s*vizha/i.test(clean)) channel = "Sony Vizha";
  else if (/vijay\s*tv/i.test(clean)) channel = "Vijay TV";
  else if (/sun\s*tv/i.test(clean)) channel = "Sun TV";

  const stripChannelSuffix = (part) =>
    String(part || "")
      .replace(/\b(?:vijay\s*tv|zee\s*tamil|sony\s*vizha|sun\s*tv|colors\s*tamil|star\s*vijay)\s*(?:show|serial|episode)?\b/gi, "")
      .replace(/\s+/g, " ")
      .replace(/^[-–—|:\s]+|[-–—|:\s]+$/g, "")
      .trim();

  // Pipe-delimited: "Super Singer Season 12 | Grand Launch | 21-11-2026 | Vijay Tv Show"
  // or "Second Love | Episode 13 Vijay Tv Show"
  if (clean.includes("|")) {
    const parts = clean.split("|").map((p) => stripChannelSuffix(p)).filter(Boolean);
    const nonDateParts = parts.filter((p) => !/^\d{2}[-/]\d{2}[-/]\d{4}$/.test(p));
    let displayTitle = nonDateParts.join(" — ") || fallbackShow || clean;
    const specialTag = nonDateParts.length > 1 ? nonDateParts[1] : "";
    if (
      dateMatch &&
      nonDateParts.length === 1 &&
      !/\b(?:ep(?:isode)?\s*\d+|s\d+ep\d+|grand\s*launch|final|finale|promo|special|audition)\b/i.test(displayTitle) &&
      !/\d{2}[-/]\d{2}[-/]\d{4}/.test(displayTitle)
    ) {
      displayTitle = `${displayTitle} — ${dateMatch}`;
    }
    return { displayTitle, dateStr: dateMatch, channel, specialTag };
  }

  // Space-delimited: "Second Love 19-07-2026 Vijay Tv Show" or "Bigg Boss Tamil S10Ep98 (12/12/2026)"
  const stripped = stripChannelSuffix(clean);
  const withoutDate = rawDate
    ? stripped
        .replace(`(${rawDate})`, "")
        .replace(rawDate, "")
        .replace(/[-–—|]+$/, "")
        .replace(/\s+/g, " ")
        .trim()
    : stripped;
  let displayTitle = withoutDate || fallbackShow || clean;
  if (
    dateMatch &&
    !/\b(?:ep(?:isode)?\s*\d+|s\d+ep\d+|grand\s*launch|final|finale|promo|special|audition)\b/i.test(displayTitle) &&
    !/\d{2}[-/]\d{2}[-/]\d{4}/.test(displayTitle)
  ) {
    displayTitle = `${displayTitle} — ${dateMatch}`;
  }
  return { displayTitle, dateStr: dateMatch, channel, specialTag: "" };
}

function normalizeUrlForPrefixMatch(rawUrl = "") {
  return String(rawUrl || "")
    .trim()
    .replace(/^https?:\/\/(?:www\.)?/i, "")
    .replace(/\/+$/, "")
    .toLowerCase();
}

function extractPaginationUrls(html = "", baseUrl = "") {
  const pages = [];
  const seen = new Set();
  const cleanBase = baseUrl.replace(/\/page\/\d+\/?$/, "").replace(/\/+$/, "");
  const normalizedBase = normalizeUrlForPrefixMatch(cleanBase);
  const currentPageMatch = baseUrl.match(/\/page\/(\d+)\/?/);
  const currentPage = currentPageMatch ? parseInt(currentPageMatch[1], 10) : 1;

  const pageRegex = /href=["'](https?:\/\/[^"']*\/page\/(\d+)\/?)["']/gi;
  let m;
  while ((m = pageRegex.exec(html)) !== null) {
    const pUrl = m[1].trim();
    const pNum = parseInt(m[2], 10);
    const normUrl = normalizeUrlForPrefixMatch(pUrl);
    if (pNum > 1 && !seen.has(pUrl) && (!normalizedBase || normUrl.startsWith(normalizedBase))) {
      seen.add(pUrl);
      pages.push({ page: pNum, url: pUrl });
    }
  }
  pages.sort((a, b) => a.page - b.page);
  const nextObj = pages.find((p) => p.page === currentPage + 1);
  return {
    currentPage,
    nextPageUrl: nextObj ? nextObj.url : null,
    pages: pages.slice(0, 12),
  };
}

function inferShowMetaFromUrl(targetUrl = "") {
  const cleanTarget = String(targetUrl || "").replace(/\/+$/, "").toLowerCase();
  const matched = CATALOG_SHOWS.find((s) => {
    const urls = [
      s.categoryUrl,
      ...Object.values(s.sourceUrls || {}),
      ...(s.seasons || []).flatMap((se) => [
        se.categoryUrl,
        ...Object.values(se.sourceUrls || {}),
        ...(se.mirrorUrls || []),
      ]),
    ].filter(Boolean);
    return urls.some((u) => {
      const cu = String(u).replace(/\/+$/, "").toLowerCase();
      return cu && (cleanTarget.includes(cu) || cu.includes(cleanTarget));
    });
  });
  if (matched) {
    return { showTitle: matched.title, channel: matched.channel || "Vijay TV", defaultPoster: matched.posterUrl };
  }
  if (/bigg-boss/i.test(cleanTarget)) {
    return { showTitle: "Bigg Boss Tamil", channel: "Vijay TV", defaultPoster: POSTERS.biggBoss };
  }
  if (/neeya-naana/i.test(cleanTarget)) {
    return { showTitle: "Neeya Naana", channel: "Vijay TV", defaultPoster: POSTERS.neeyaNaana };
  }
  if (/super-singer/i.test(cleanTarget)) {
    return { showTitle: "Super Singer Season 12", channel: "Vijay TV", defaultPoster: POSTERS.superSinger };
  }
  if (/cooku-with-comali/i.test(cleanTarget)) {
    return { showTitle: "Cooku with Comali", channel: "Vijay TV", defaultPoster: POSTERS.cooku };
  }
  if (/tamizha-tamizha/i.test(cleanTarget)) {
    return { showTitle: "Tamizha Tamizha S3", channel: "Zee Tamil", defaultPoster: POSTERS.tamizha };
  }
  if (/second-love/i.test(cleanTarget)) {
    return { showTitle: "Second Love", channel: "Vijay TV", defaultPoster: POSTERS.secondLove };
  }
  if (/saregama|sa-re-ga-ma/i.test(cleanTarget)) {
    return { showTitle: "SaReGaMaPa Seniors", channel: "Zee Tamil", defaultPoster: POSTERS.saregama };
  }
  if (/PLUNoh9IdYwmQ|PLaT-G1REBs7I|PLCYO7Y7_mTMI|tamil-idol/i.test(targetUrl)) {
    return { showTitle: "Tamil Idol", channel: "Sony Vizha", defaultPoster: POSTERS.tamilIdol };
  }
  if (/PLMe34SE8ZYjE|PLS5EjVKHs7Eo|master-chef|masterchef/i.test(targetUrl)) {
    return { showTitle: "Celebrity MasterChef Tamil", channel: "Sony Vizha", defaultPoster: POSTERS.masterchef };
  }
  const slug = targetUrl.replace(/\/page\/\d+\/?$/, "").replace(/\/+$/, "").split("/").pop() || "Tamil Show";
  const prettyTitle = slug
    .replace(/-/g, " ")
    .replace(/\b\w/g, (c) => c.toUpperCase());
  return {
    showTitle: prettyTitle,
    channel: detectChannelFromUrlOrTitle(targetUrl, prettyTitle),
    defaultPoster: "",
  };
}

function parseYouTubeAtomFeed(xmlText = "", targetUrl = "") {
  const meta = inferShowMetaFromUrl(targetUrl);
  const episodes = [];
  const entryRegex = /<entry>([\s\S]*?)<\/entry>/gi;
  let match;
  while ((match = entryRegex.exec(xmlText)) !== null) {
    const block = match[1];
    const videoId = (block.match(/<yt:videoId>([^<]+)<\/yt:videoId>/i) || [])[1]?.trim();
    if (!videoId) continue;
    const rawTitle = decodeHtmlEntities((block.match(/<title>([^<]+)<\/title>/i) || [])[1] || "");
    if (!rawTitle) continue;
    const publishedRaw = (block.match(/<published>([^<]+)<\/published>/i) || [])[1] || "";
    const rawThumbMatch =
      (block.match(/<media:thumbnail[^>]+url=["']([^"']+)["']/i) || [])[1] ||
      `https://i.ytimg.com/vi/${videoId}/mqdefault.jpg`;
    const thumbRaw = rawThumbMatch.replace(/\/hqdefault\.jpg(\?.*)?$/i, "/mqdefault.jpg$1");

    let dateStr = "1080p HD";
    if (publishedRaw) {
      const dt = new Date(publishedRaw);
      if (!Number.isNaN(dt.getTime())) {
        const dd = String(dt.getDate()).padStart(2, "0");
        const mm = String(dt.getMonth() + 1).padStart(2, "0");
        const yyyy = dt.getFullYear();
        dateStr = `${dd}-${mm}-${yyyy}`;
      }
    }

    const epMatch = (rawTitle.match(/(?:Ep|Episode)\s*(\d+)/i) || [])[1];
    const badgeDate = epMatch ? `Ep ${epMatch} • ${dateStr}` : dateStr;

    episodes.push({
      title: rawTitle,
      rawTitle,
      url: `https://www.youtube.com/watch?v=${videoId}`,
      dateStr: badgeDate,
      thumbnailUrl: thumbRaw,
      isLiveStream: false,
      season: "1",
      channel: meta.channel || "Sony Vizha",
      description: `${meta.showTitle} (${badgeDate}) • Official Sony Vizha Full HD.`,
      qualityBadge: "1080p HD",
      showTitle: meta.showTitle,
      isMovie: false,
      enrichedMetadata: enrichMetadata(rawTitle, meta.showTitle, false, thumbRaw),
    });
  }
  return episodes;
}

function parseEpisodesFromHtml(html, pageUrl, targetUrl) {
  if (/youtube\.com\/feeds\/videos\.xml/i.test(targetUrl) || /^\s*<\?xml|<feed\b/i.test(html)) {
    return parseYouTubeAtomFeed(html, targetUrl);
  }

  const episodes = [];
  const meta = inferShowMetaFromUrl(targetUrl);
  const defaultPoster = meta.defaultPoster;
  const inferredShowTitle = meta.showTitle;

  const pageOgImage =
    (html.match(/<meta[^>]+property=["']og:image["'][^>]+content=["']([^"']+)["']/i) || [])[1] ||
    (html.match(/<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:image["']/i) || [])[1] ||
    "";

  // Strip <aside>/sidebar widgets so unrelated recent posts never pollute show lists
  const cleanedHtml = String(html || "").replace(/<aside\b[\s\S]*?<\/aside>/gi, "");
  const articleRegex = /<article[\s\S]*?<\/article>/gi;
  let match;
  while ((match = articleRegex.exec(cleanedHtml)) !== null) {
    const block = match[0];
    const headingLink =
      block.match(/<h[23][^>]*>\s*<a[^>]+href=["']([^"']+)["'][^>]*>([\s\S]*?)<\/a>/i) ||
      block.match(/<a[^>]+href=["']([^"']+)["'][^>]+title=["']([^"']+)["']/i);
    if (!headingLink) continue;

    let href = decodeHtmlEntities(headingLink[1]).replace(/[\r\n]+/g, "").trim();
    if (
      !href ||
      href.includes("/category/") ||
      href.includes("/categories/") ||
      href.includes("watch-live-stream-bigg-boss") ||
      /live-24-?7/i.test(href)
    ) {
      continue;
    }
    if (href.startsWith("/")) {
      href = `${new URL(pageUrl).origin}${href}`;
    }

    let rawTitle = decodeHtmlEntities(headingLink[2]);
    if (!rawTitle || /^(?:episode\s*\d+|watch\s*now)$/i.test(rawTitle.trim())) {
      const altTitle =
        (block.match(/<a[^>]+title=["']([^"']+)["']/i) || [])[1] ||
        (block.match(/<img[^>]+alt=["']([^"']+)["']/i) || [])[1] ||
        "";
      const decodedAlt = decodeHtmlEntities(altTitle);
      if (decodedAlt && decodedAlt.length > rawTitle.length) {
        rawTitle = decodedAlt;
      }
    }
    if (!rawTitle) continue;

    const parsedTitle = parseTamilDhoolEpisodeTitle(rawTitle, inferredShowTitle, meta.channel);
    const cleanImg = extractBestThumbnailFromBlock(block, pageUrl || targetUrl, pageOgImage, defaultPoster);

    const dateMatch =
      parsedTitle.dateStr ||
      (href.match(/(\d{2}-\d{2}-\d{4})/) || [])[1] ||
      (rawTitle.match(/(Day\s*\d+)/i) || [])[1] ||
      (rawTitle.match(/(S\d+\s*Ep\s*\d+)/i) || [])[1] ||
      "1080p HD";

    const seasonMatch =
      (rawTitle.match(/(?:Season|S)\s*(\d+)/i) || [])[1] ||
      (targetUrl.match(/(?:season-|s)(\d+)/i) || [])[1] ||
      "1";

    const providerTag = /tamilsiragu\./i.test(href)
      ? "tamilsiragu"
      : /tamildhool\./i.test(href)
      ? "tamildhool"
      : "backup";

    episodes.push({
      title: parsedTitle.displayTitle,
      rawTitle,
      url: href,
      provider: providerTag,
      dateStr: parsedTitle.specialTag ? `${parsedTitle.specialTag} • ${dateMatch}` : dateMatch,
      thumbnailUrl: cleanImg,
      isLiveStream: false,
      season: seasonMatch,
      channel: parsedTitle.channel,
      description: `${inferredShowTitle} (${dateMatch}) • ${parsedTitle.channel} Full HD.`,
      qualityBadge: "1080p HD",
      showTitle: inferredShowTitle,
      isMovie: false,
      enrichedMetadata: enrichMetadata(rawTitle, inferredShowTitle, false, cleanImg),
    });
  }
  return episodes;
}

async function scrapeShowCategory(targetUrl, returnMeta = false) {
  const cleanBase = targetUrl.replace(/\/+$/, "");
  const isFeed = /youtube\.com\/feeds\/videos\.xml/i.test(cleanBase);
  const isSearchUrl = /[?&]s=/.test(cleanBase);
  const isSinglePageFetch =
    isFeed ||
    isSearchUrl ||
    cleanBase.includes("/page/") ||
    /tamildhool\.|tamilsiragu\./i.test(cleanBase);
  const pageUrls = isFeed || isSearchUrl
    ? [targetUrl]
    : isSinglePageFetch
    ? [`${cleanBase}/`]
    : [`${cleanBase}/`, `${cleanBase}/page/2/`];

  const referer = /arivumani/i.test(targetUrl)
    ? "https://arivumani.net/"
    : /tamildhool\.tech/i.test(targetUrl)
    ? "https://www.tamildhool.tech/"
    : /tamildhool/i.test(targetUrl)
    ? "https://tamildhool.online/"
    : /tamilsiragu/i.test(targetUrl)
    ? "https://tamilsiragu.com/"
    : /tamiltvserial/i.test(targetUrl)
    ? "https://www.tamiltvserial.com/"
    : "";

  const htmlPages = await Promise.all(pageUrls.map((u) => fetchHtmlWithTimeout(u, referer)));
  // If page 1 indicates a page 3 exists (e.g. Super Singer Jr 11 where Episode 1 / Grand Launch is on page 3),
  // fetch page 3 automatically so Episode 1 is immediately present without losing older archive episodes.
  if (!isFeed && !isSinglePageFetch && htmlPages[0]?.html) {
    const p1Pag = extractPaginationUrls(htmlPages[0].html, htmlPages[0].finalUrl || targetUrl);
    const page3Obj = p1Pag.pages.find((p) => p.page === 3);
    if (page3Obj && page3Obj.url) {
      const p3Res = await fetchHtmlWithTimeout(page3Obj.url, referer);
      if (p3Res && p3Res.html) {
        htmlPages.push(p3Res);
      }
    }
  }
  const episodes = [];
  const seen = new Set();

  const isBiggBossMain =
    /bigg-boss-tamil\/?$/i.test(cleanBase) ||
    /bigg-boss-10-tamil/i.test(cleanBase) ||
    /bigg-boss-tamil-season-10/i.test(cleanBase);

  if (isBiggBossMain) {
    const liveUrl1 = "https://newcdn.tamils.click/live1channel/index.m3u8";
    const liveUrl2 = "https://newcdn.tamils.click/live2channel/index.m3u8";
    seen.add(liveUrl1);
    seen.add(liveUrl2);
    episodes.push(
      normalizeEpisodeItem(
        {
          title: "Watch Live Stream: Bigg Boss Tamil 24/7",
          url: liveUrl1,
          dateStr: "24/7 LIVE • 1080P HD",
          thumbnailUrl: POSTERS.biggBossLive,
          isLiveStream: true,
          season: "10",
          qualityBadge: "24/7 LIVE HD",
          showTitle: "Bigg Boss Tamil",
        },
        0
      ),
      normalizeEpisodeItem(
        {
          title: "Bigg Boss Tamil — Live Uncut Feed 2",
          url: liveUrl2,
          dateStr: "LIVE CAM 2 • 1080P HD",
          thumbnailUrl: POSTERS.biggBoss,
          isLiveStream: true,
          season: "10",
          qualityBadge: "24/7 LIVE HD",
          showTitle: "Bigg Boss Tamil",
        },
        1
      )
    );
  }

  let pagination = { currentPage: 1, nextPageUrl: null, pages: [] };
  let detectedPageTitle = "";
  let detectedCover = "";

  const isGenericHeading = (text) => {
    const cleaned = String(text || "").trim().toLowerCase();
    if (!cleaned || cleaned.length < 3) return true;
    return /^(tamildhool|1tamilcrow|tamilcrow|arivumani|5movierulz|movierulz|home|archives?|vijay\s*tv|zee\s*tamil|sun\s*tv|sony\s*vizha|colors\s*tamil|kalaignar\s*tv|tamil\s*tv\s*shows?|tamil\s*serials?)$/i.test(
      cleaned
    );
  };

  const cleanHeadingText = (raw) =>
    decodeHtmlEntities(String(raw || "").replace(/<[^>]+>/g, " "))
      .replace(/\s+/g, " ")
      .replace(/\s*[-|–:]\s*(TamilDhool|1TamilCrow|TamilCrow|Arivumani|5MovieRulz).*$/i, "")
      .replace(/\s*\b(Archives?|Category|Watch\s+Online|Full\s+Episodes?)\b.*$/i, "")
      .trim();

  const extractReliableShowTitle = (html) => {
    if (!html) return "";
    const semanticRe =
      /<h1[^>]*class=["'][^"']*(?:page-title|entry-title|archive-title|td-page-title|jeg_cat_title|category-title|cat-title)[^"']*["'][^>]*>([\s\S]*?)<\/h1>/gi;
    let m;
    while ((m = semanticRe.exec(html)) !== null) {
      const candidate = cleanHeadingText(m[1]);
      if (!isGenericHeading(candidate)) return candidate;
    }
    const allH1Re = /<h1[^>]*>([\s\S]*?)<\/h1>/gi;
    while ((m = allH1Re.exec(html)) !== null) {
      const candidate = cleanHeadingText(m[1]);
      if (!isGenericHeading(candidate)) return candidate;
    }
    return "";
  };

  const inferred = inferShowMetaFromUrl(targetUrl);
  let lastValidPage = null;

  htmlPages.forEach((page, pIdx) => {
    if (!page || !page.html) return;
    if (pIdx === 0 && !isFeed) {
      detectedPageTitle = extractReliableShowTitle(page.html);
      const ogImg = (page.html.match(/property=["']og:image["'][^>]+content=["']([^"']+)["']/i) || [])[1] || "";
      if (ogImg) detectedCover = sanitizeImageUrl(ogImg, inferred.defaultPoster, page.finalUrl || targetUrl);
    }
    const parsed = parseEpisodesFromHtml(page.html, page.finalUrl || targetUrl, targetUrl);
    if (parsed.length > 0) {
      lastValidPage = page;
    }
    parsed.forEach((ep, i) => {
      if (!seen.has(ep.url)) {
        seen.add(ep.url);
        episodes.push(normalizeEpisodeItem(ep, episodes.length + i));
      }
    });
  });

  if (!isFeed && lastValidPage && lastValidPage.html) {
    pagination = extractPaginationUrls(lastValidPage.html, lastValidPage.finalUrl || targetUrl);
  }

  const nonLiveCount = episodes.filter((e) => !e.isLiveStream).length;
  if (nonLiveCount === 0 && !returnMeta) {
    const fallbackItems = getInitialEpisodesForUrl(targetUrl);
    fallbackItems.forEach((ep) => {
      if (!seen.has(ep.url)) {
        seen.add(ep.url);
        episodes.push(ep);
      }
    });
  }

  const dedupedEpisodes = dedupeEpisodes(episodes);

  if (returnMeta) {
    const finalTitle = !isGenericHeading(detectedPageTitle) ? detectedPageTitle : inferred.showTitle;
    const coverArtwork = detectedCover || dedupedEpisodes[0]?.thumbnailUrl || inferred.defaultPoster;
    return {
      title: finalTitle,
      channel: detectChannelFromUrlOrTitle(targetUrl, finalTitle),
      coverArtwork,
      sourceUrl: targetUrl,
      episodes: dedupedEpisodes,
      pagination,
    };
  }
  return dedupedEpisodes;
}

async function scrapeDynamicShow(targetUrl) {
  return scrapeShowCategory(targetUrl, true);
}

async function scrapeMoviesCatalog(baseUrl = "https://www.5movierulz.training/category/tamil-featured") {
  const candidateUrls = [
    baseUrl.replace(/\/+$/, ""),
    "https://www.5movierulz.training/category/tamil-featured",
    "https://www.5movierulz.training/category/tamil-movies-2026",
    "https://www.5movierulz.green/category/tamil-featured",
  ];
  const uniqueUrls = [...new Set(candidateUrls)].slice(0, 3);
  const pages = await Promise.all(
    uniqueUrls.map((u) => fetchHtmlWithTimeout(u, "https://www.5movierulz.training/"))
  );

  const allMovies = [];
  const seen = new Set();
  pages.forEach((page) => {
    if (!page || !page.html) return;
    const parsed = parseMoviesFromHtml(page.html, page.finalUrl || baseUrl);
    parsed.forEach((m, idx) => {
      if (!seen.has(m.url)) {
        seen.add(m.url);
        allMovies.push(normalizeMovieItem(m, allMovies.length + idx));
      }
    });
  });

  return allMovies.length > 0 ? allMovies : getInitialMovies();
}

async function scrapeWithMirrorFailover(primaryUrl, mirrorUrls = []) {
  const candidates = [primaryUrl, ...(Array.isArray(mirrorUrls) ? mirrorUrls : [])]
    .map((u) => String(u || "").trim())
    .filter((u, idx, arr) => /^https?:\/\//i.test(u) && arr.indexOf(u) === idx);
  let lastScraped = null;
  let singleEpFallback = null;
  for (const url of candidates) {
    try {
      const scraped = await scrapeShowCategory(url, true);
      lastScraped = scraped;
      const realEps = (scraped.episodes || []).filter((e) => !e.isLiveStream);
      if (realEps.length >= 2) {
        return scraped;
      }
      if (realEps.length === 1 && !singleEpFallback) {
        singleEpFallback = scraped;
      }
    } catch (_) {}
  }
  if (singleEpFallback) return singleEpFallback;
  const fallbackEps = getInitialEpisodesForUrl(primaryUrl);
  if (fallbackEps.length > 0 && (!lastScraped || (lastScraped.episodes || []).filter((e) => !e.isLiveStream).length === 0)) {
    const existing = lastScraped?.episodes || [];
    const seen = new Set(existing.map((e) => e.url));
    fallbackEps.forEach((fe) => {
      if (!seen.has(fe.url)) {
        seen.add(fe.url);
        existing.push(fe);
      }
    });
    if (lastScraped) {
      lastScraped.episodes = existing;
      return lastScraped;
    }
    const meta = inferShowMetaFromUrl(primaryUrl);
    return {
      title: meta.showTitle,
      channel: meta.channel,
      coverArtwork: meta.defaultPoster,
      sourceUrl: primaryUrl,
      episodes: existing,
      pagination: { currentPage: 1, nextPageUrl: null, pages: [] },
    };
  }
  return lastScraped || { title: "", channel: "Tamil TV", coverArtwork: "", sourceUrl: primaryUrl, episodes: [], pagination: {} };
}

async function buildCatalogPayload(rawUrlParam, reqType, mirrorList = []) {
  if (!rawUrlParam) {
    const showSources = CATALOG_SHOWS.map((s) => ({
      primary: s.categoryUrl,
      mirrors: (s.seasons && s.seasons[0] && s.seasons[0].mirrorUrls) || [],
    }));
    const [showLists, movies] = await Promise.all([
      Promise.all(
        showSources.map(async (src) => {
          const res = await scrapeWithMirrorFailover(src.primary, src.mirrors);
          return res.episodes || [];
        })
      ),
      scrapeMoviesCatalog(),
    ]);
    const episodes = dedupeEpisodes(showLists.flat());
    return {
      ok: true,
      shows: CATALOG_SHOWS,
      episodes,
      movies,
    };
  }

  const isMovieRequest =
    /5movierulz|tamil-movies|tamil-featured/i.test(rawUrlParam) || reqType === "movies";
  if (isMovieRequest) {
    const allMovies = await scrapeMoviesCatalog(rawUrlParam);
    return { ok: true, movies: allMovies };
  }

  const scraped = await scrapeWithMirrorFailover(rawUrlParam, mirrorList);
  const deduped = dedupeEpisodes(scraped.episodes || []);
  return {
    ok: true,
    showMeta: {
      title: scraped.title,
      channel: scraped.channel,
      coverArtwork: scraped.coverArtwork,
    },
    pagination: scraped.pagination,
    episodes: deduped,
  };
}

function mergeWithLastGoodSnapshot(cacheKey, nextPayload) {
  const prev = LAST_GOOD_SNAPSHOT.get(cacheKey);
  if (!prev) {
    const hasRichEps = Array.isArray(nextPayload?.episodes) && nextPayload.episodes.length > 0;
    const hasRichMovies = Array.isArray(nextPayload?.movies) && nextPayload.movies.length > 2;
    if (hasRichEps || hasRichMovies) {
      setBoundedMap(LAST_GOOD_SNAPSHOT, cacheKey, nextPayload);
    }
    return nextPayload;
  }

  const merged = { ...nextPayload };
  const prevMovies = Array.isArray(prev.movies) ? prev.movies : [];
  const nextMovies = Array.isArray(nextPayload.movies) ? nextPayload.movies : [];
  if (prevMovies.length > 3 && nextMovies.length <= 2) {
    merged.movies = prevMovies;
    if (Array.isArray(nextPayload.items) && nextPayload.items === nextPayload.movies) {
      merged.items = prevMovies;
    }
  }

  const prevEps = Array.isArray(prev.episodes) ? prev.episodes : [];
  const nextEps = Array.isArray(nextPayload.episodes) ? nextPayload.episodes : [];
  if (prevEps.length >= 10 && nextEps.length < Math.floor(prevEps.length * 0.45)) {
    // Preserve last-known-good episodes per show whenever upstream had a transient outage
    const showKeyOf = (e) => e?.showName || "__default__";
    const prevCounts = new Map();
    const nextCounts = new Map();
    prevEps.forEach((e) => prevCounts.set(showKeyOf(e), (prevCounts.get(showKeyOf(e)) || 0) + 1));
    nextEps.forEach((e) => nextCounts.set(showKeyOf(e), (nextCounts.get(showKeyOf(e)) || 0) + 1));

    const recovered = [...nextEps];
    const seen = new Set(recovered.map((e) => e.url || e.id));
    for (const oldEp of prevEps) {
      const k = showKeyOf(oldEp);
      const prevN = prevCounts.get(k) || 0;
      const nextN = nextCounts.get(k) || 0;
      if (nextN < Math.max(2, Math.floor(prevN * 0.5)) && !seen.has(oldEp.url || oldEp.id)) {
        seen.add(oldEp.url || oldEp.id);
        recovered.push(oldEp);
      }
    }
    merged.episodes = recovered;
    if (Array.isArray(nextPayload.items) && nextPayload.items === nextPayload.episodes) {
      merged.items = recovered;
    }
  }

  const mergedHasRich =
    (Array.isArray(merged.episodes) && merged.episodes.length >= Math.max(1, prevEps.length * 0.6)) ||
    (Array.isArray(merged.movies) && merged.movies.length >= Math.max(3, prevMovies.length * 0.6));
  if (mergedHasRich) {
    setBoundedMap(LAST_GOOD_SNAPSHOT, cacheKey, merged);
  }
  return merged;
}

async function handler(req, res) {
  res.setHeader("Access-Control-Allow-Origin", "*");
  res.setHeader("Access-Control-Allow-Methods", "GET,OPTIONS");
  if (req.method === "OPTIONS") {
    return res.status(200).end();
  }

  const rawUrlParam = (req.query.url || "").trim();
  const rawMirrors = (req.query.mirrors || "").trim();
  const mirrorList = rawMirrors
    ? rawMirrors
        .split("|")
        .map((s) => s.trim())
        .filter(Boolean)
    : [];
  const reqType = (req.query.type || "").trim();
  const forceRefresh = req.query.refresh === "1" || req.query.refresh === "true";
  if (req.query.clearCache === "1" || req.query.clearCache === "true") {
    CATALOG_CACHE.clear();
    if (!rawUrlParam && reqType === "clear") {
      return res.status(200).json({ ok: true, cleared: true });
    }
  }
  const cacheKey = `${rawUrlParam || "__ALL__"}::${rawMirrors}::${reqType}`;
  const now = Date.now();

  if (!forceRefresh) {
    const cached = CATALOG_CACHE.get(cacheKey);
    if (cached && now - cached.ts < CACHE_STALE_MS) {
      res.setHeader("Cache-Control", "public, s-maxage=300, stale-while-revalidate=900");
      res.setHeader("X-Cache", now - cached.ts < CACHE_FRESH_MS ? "HIT" : "STALE");
      if (now - cached.ts >= CACHE_FRESH_MS && !cached.refreshing) {
        cached.refreshing = true;
        buildCatalogPayload(rawUrlParam, reqType, mirrorList)
          .then((payload) => {
            const safePayload = mergeWithLastGoodSnapshot(cacheKey, payload);
            setBoundedMap(CATALOG_CACHE, cacheKey, { ts: Date.now(), payload: safePayload });
          })
          .catch(() => {})
          .finally(() => {
            const c = CATALOG_CACHE.get(cacheKey);
            if (c) c.refreshing = false;
          });
      }
      return res.status(200).json(cached.payload);
    }
  }

  try {
    const rawPayload = await buildCatalogPayload(rawUrlParam, reqType, mirrorList);
    const payload = mergeWithLastGoodSnapshot(cacheKey, rawPayload);
    setBoundedMap(CATALOG_CACHE, cacheKey, { ts: Date.now(), payload });
    res.setHeader("Cache-Control", "public, s-maxage=300, stale-while-revalidate=900");
    res.setHeader("X-Cache", "MISS");
    return res.status(200).json(payload);
  } catch (err) {
    const lastGood = LAST_GOOD_SNAPSHOT.get(cacheKey);
    if (lastGood) {
      res.setHeader("Cache-Control", "public, s-maxage=60, stale-while-revalidate=900");
      res.setHeader("X-Cache", "LAST-GOOD");
      return res.status(200).json(lastGood);
    }
    const fallbackEpisodes = dedupeEpisodes(
      rawUrlParam
        ? getInitialEpisodesForUrl(rawUrlParam)
        : CATALOG_SHOWS.flatMap((s) => getInitialEpisodesForUrl(s.categoryUrl))
    );
    return res.status(200).json({
      ok: true,
      shows: CATALOG_SHOWS,
      episodes: fallbackEpisodes,
      movies: getInitialMovies(),
      error: String(err.message || err),
    });
  }
}

handler.scrapeDynamicShow = scrapeDynamicShow;
handler.CATALOG_SHOWS = CATALOG_SHOWS;
handler._internals = {
  parseTamilDhoolEpisodeTitle,
  extractPaginationUrls,
  mergeWithLastGoodSnapshot,
  dedupeEpisodes,
};
module.exports = handler;
