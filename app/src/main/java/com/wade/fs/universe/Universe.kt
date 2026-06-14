// universe/Universe.kt
package com.wade.fs.universe

val TW_TWSE50 = listOf(
    "2330","2317","2454","2382","2308","3711","2303","2412","2882","1301",
    "1303","1326","2886","2891","2884","2881","5880","2885","2892","2883",
    "2887","2890","2207","2357","2408","2379","3034","2395","4938","2327",
    "2347","2801","1402","1216","2912","9910","2615","2609","2603","2301",
    "3008","2356","3045","4904","2353","2352","2388","6505","1101","2002",
)

val TW_NAMES = mapOf(
    "2330" to "台積電", "2317" to "鴻海",   "2454" to "聯發科", "2382" to "廣達",
    "2308" to "台達電", "3711" to "日月光", "2303" to "聯電",   "2412" to "中華電",
    "2882" to "國泰金", "1301" to "台塑",   "1303" to "南亞",   "1326" to "台化",
    "2886" to "兆豐金", "2891" to "中信金", "2884" to "玉山金", "2881" to "富邦金",
    "5880" to "合庫金", "2885" to "元大金", "2892" to "第一金", "2883" to "開發金",
    "2887" to "台新金", "2890" to "永豐金", "2207" to "和泰車", "2357" to "華碩",
    "2408" to "南亞科", "2379" to "瑞昱",   "3034" to "聯詠",   "2395" to "研華",
    "4938" to "和碩",   "2327" to "國巨",   "2347" to "聯強",   "2801" to "彰銀",
    "1402" to "遠東新", "1216" to "統一",   "2912" to "統一超", "9910" to "豐泰",
    "2615" to "萬海",   "2609" to "陽明",   "2603" to "長榮",   "2301" to "光寶科",
    "3008" to "大立光", "2356" to "英業達", "3045" to "台灣大", "4904" to "遠傳",
    "2353" to "宏碁",   "2352" to "佳世達", "2388" to "威盛",   "6505" to "台塑化",
    "1101" to "台泥",   "2002" to "中鋼",
)

val TW_SECTORS = mapOf(
    "2330" to "半導體", "2317" to "電子",   "2454" to "半導體", "2382" to "電子",
    "2308" to "電子",   "3711" to "半導體", "2303" to "半導體", "2412" to "電信",
    "2882" to "金融",   "1301" to "塑化",   "1303" to "塑化",   "2886" to "金融",
    "2603" to "航運",   "2609" to "航運",   "2615" to "航運",   "3008" to "光學",
)

val US_SP100 = listOf(
    "AAPL","MSFT","NVDA","AMZN","GOOGL","META","TSLA","AVGO","ORCL","JPM",
    "V","MA","BAC","WFC","GS","LLY","UNH","JNJ","ABBV","MRK",
    "WMT","HD","COST","MCD","PG","XOM","CVX","COP","RTX","HON",
    "T","VZ","CMCSA","DIS","NFLX","AMD","QCOM","TXN","INTC","MU",
    "CRM","ADBE","NOW","INTU","UBER","KO","PEP","PM","NEE","BRK-B",
)

val US_NAMES = mapOf(
    "AAPL" to "Apple",      "MSFT" to "Microsoft",  "NVDA" to "NVIDIA",
    "AMZN" to "Amazon",     "GOOGL" to "Alphabet",  "META" to "Meta",
    "TSLA" to "Tesla",      "AVGO" to "Broadcom",   "JPM" to "JPMorgan",
    "V" to "Visa",          "MA" to "Mastercard",   "BAC" to "Bank of America",
    "LLY" to "Eli Lilly",   "UNH" to "UnitedHealth","JNJ" to "J&J",
    "WMT" to "Walmart",     "HD" to "Home Depot",   "XOM" to "ExxonMobil",
    "KO" to "Coca-Cola",    "PEP" to "PepsiCo",     "NFLX" to "Netflix",
    "AMD" to "AMD",         "QCOM" to "Qualcomm",   "TXN" to "Texas Instruments",
    "CRM" to "Salesforce",  "ADBE" to "Adobe",      "UBER" to "Uber",
    "DIS" to "Disney",      "CMCSA" to "Comcast",   "NEE" to "NextEra Energy",
)

val US_SECTORS = mapOf(
    "AAPL" to "Tech",   "MSFT" to "Tech",   "NVDA" to "Semis",  "AMZN" to "Consumer",
    "GOOGL" to "Tech",  "META" to "Tech",   "TSLA" to "Auto",   "JPM" to "Finance",
    "V" to "Finance",   "MA" to "Finance",  "LLY" to "Health",  "UNH" to "Health",
    "WMT" to "Retail",  "XOM" to "Energy",  "KO" to "Consumer", "NEE" to "Utilities",
)
