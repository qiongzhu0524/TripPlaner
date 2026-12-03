package tripplaner.itinerary

internal val sampleTrip = Trip(
    destination = "成都",
    dateRange = "2027 年 4 月 16 日至 18 日",
    days = listOf(
        TripDay(
            id = 1,
            date = "4 月 16 日 · 周五",
            title = "老城慢游",
            area = "青羊区 · 武侯区",
            stops = listOf(
                Stop("kuanzhai", "09:30", "宽窄巷子", "青羊区金河路口", 75),
                Stop("park", "11:15", "人民公园", "青羊区少城路", 90),
                Stop("wuhou", "14:00", "武侯祠", "武侯区武侯祠大街 231 号", 120, "购票方式及开放时间待确认"),
            ),
            legs = listOf(Leg("kuanzhai", "park", "步行", 15), Leg("park", "wuhou", "公交", 30)),
        ),
        TripDay(
            id = 2,
            date = "4 月 17 日 · 周六",
            title = "从熊猫基地到太古里",
            area = "成华区 · 锦江区",
            stops = listOf(
                Stop("panda", "08:30", "成都大熊猫繁育研究基地", "成华区熊猫大道 1375 号", 180, "门票、入园时间和入口待确认"),
                Stop("chunxi", "12:45", "春熙路午餐", "锦江区春熙路商圈", 75),
                Stop("taikoo", "14:30", "太古里与大慈寺", "锦江区中纱帽街附近", 120),
            ),
            legs = listOf(Leg("panda", "chunxi", "公交转地铁", 65), Leg("chunxi", "taikoo", "步行", 10)),
        ),
        TripDay(
            id = 3,
            date = "4 月 18 日 · 周日",
            title = "草堂与金沙",
            area = "青羊区",
            stops = listOf(
                Stop("cottage", "09:00", "杜甫草堂", "青羊区青华路 37 号", 120, "开放时间待确认"),
                Stop("jinsha", "13:30", "金沙遗址博物馆", "青羊区金沙遗址路 2 号", 150, "开放时间及预约方式待确认"),
            ),
            legs = listOf(Leg("cottage", "jinsha", "公交", 35)),
        ),
    ),
)
