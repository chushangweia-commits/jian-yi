package com.jianyi.yixue.app;

/** The three observations always follow the engine's bottom-first line order. */
final class TrigramLesson {
    static final int LAKE = 2, FIRE = 3, WIND = 5, WATER = 6;
    static final String ARTICLE = "https://www.bilibili.com/opus/250663946482152786";
    static final String LAYERS_VIDEO = "https://www.bilibili.com/video/BV1x4411i7JJ/";
    static final String SHAPE_VIDEO = "https://www.bilibili.com/video/BV1wb411j7EB/";
    static final String[] POSITIONS = {"初爻", "中爻", "上爻"};

    static final class Observation {
        final String name, detail;
        final float x, y;
        Observation(String name, String detail, float x, float y) {
            this.name = name;
            this.detail = detail;
            this.x = x;
            this.y = y;
        }
    }

    final int id;
    final String object, art, phrase, view, description;
    final Observation[] lines;

    private TrigramLesson(int id, String object, String art, String phrase, String view,
                          String description, Observation... lines) {
        this.id = id;
        this.object = object;
        this.art = art;
        this.phrase = phrase;
        this.view = view;
        this.description = description;
        this.lines = lines;
    }

    String title() { return MeihuaEngine.trigramName(id) + "为" + object; }
    String polarity(int line) { return MeihuaEngine.trigramBits(id)[line] == 1 ? "阳" : "阴"; }

    static TrigramLesson forId(int id) {
        return ALL[(id >= 1 && id <= ALL.length ? id : WATER) - 1];
    }

    private static final TrigramLesson[] ALL = {
        new TrigramLesson(1, "天", "qian", "仰看长空", "三层都取空明",
            "顺着高云往上看，视野一层层展开。三爻全是阳，在这幅图里都取天空的清透与开阔。",
            new Observation("云上的天光", "从低处的一线天光读起，初爻取开阔的空气。", .36f, .74f),
            new Observation("空中的光", "视线向上，仍然可以透过去，中间也是阳爻。", .56f, .50f),
            new Observation("晴空深处", "再往高处仍是晴空。三个位置都取空明之象。", .60f, .23f)),
        new TrigramLesson(2, "泽", "dui", "一岸望远水", "一岸之外，目光尽处都是水",
            "从上方的一小段岸边向湖里看。水面铺开，一直延伸到画外。把这一岸与两层水放在一起，就能读到兑。",
            new Observation("湖心", "从画面下方的开阔水域读起，初爻取流动的水。", .55f, .81f),
            new Observation("岸外的水", "目光向岸边移，经过的仍是水，所以第二爻也取阳。", .43f, .52f),
            new Observation("一条湖岸", "到画面上方才遇到一条岸。泥土有形，最上面的一爻取阴。", .47f, .13f)),
        new TrigramLesson(3, "火", "li", "看烛芯和外焰", "一枚烛芯，一团外焰",
            "先找那根看得见的烛芯，再看两侧透亮的火焰。把卦形竖过来，沿着焰、芯、焰读过去。",
            new Observation("左侧外焰", "转过卦形后，初爻在左。这里取火焰的轻盈和升腾。", .461f, .40f),
            new Observation("实在的烛芯", "目光回到火焰中央。蜡托着有形的烛芯，中间的阴爻就取这一点。", .497f, .49f),
            new Observation("右侧外焰", "烛芯右边仍是同一团火的外焰，与左侧一起围住中间的实芯。", .532f, .40f)),
        new TrigramLesson(4, "雷", "zhen", "看低云下的一闪", "云层压低，亮光从下方闪出",
            "两层暗云显得厚而沉，云下一道闪电格外明快。这幅雷象取云与电的上下位置，也取静中忽然一动。",
            new Observation("云下闪电", "先看低处劈开的亮光。急而明的一瞬，取初爻的阳。", .563f, .73f),
            new Observation("低垂的云", "电光之上，低云挡住了光。这一爻取乌云厚密的样子。", .57f, .49f),
            new Observation("上层阴云", "目光再往上，云层仍显得厚重。与中爻合起来，衬出下面那一动。", .40f, .23f)),
        new TrigramLesson(5, "风", "xun", "从草叶看风", "地面安稳，草叶显出风向",
            "风本身很难看见。顺着草叶向同一侧倾斜的方向，就能看出地面之上的空气正在流动。",
            new Observation("扎根的地面", "草根扎在有形的土地里。最下面的阴爻取这层实地。", .54f, .87f),
            new Observation("草梢间的风", "草梢一齐偏向一边，中爻取穿过草叶的气流。", .52f, .50f),
            new Observation("更高的空气", "地面以上仍是风可以通过的空间，上爻也取阳。", .62f, .22f)),
        new TrigramLesson(6, "水", "kan", "横看两岸", "从一岸看到另一岸",
            "从近岸望向对岸，先是土，再是随河道转弯的水，然后又是土。两岸的阴爻，中间的阳爻，都能在这条河里找到。",
            new Observation("近岸的土", "先落在画面下方的土岸。泥土沉实，有自己的形状，初爻取阴。", .50f, .83f),
            new Observation("两岸间的水", "沿那道水纹看过去，河道一弯，水就跟着转。中爻取它流动而无定形。", .53f, .55f),
            new Observation("对岸的土", "目光越过水流，又遇到泥岸。两道阴爻把中间的阳爻夹在里面。", .49f, .23f)),
        new TrigramLesson(7, "山", "gen", "顺山体仰望", "山体之上才见晴空",
            "从山脚沿山脊往上，两层都是厚实的山体。越过山尖，视线才进入开阔的空气。",
            new Observation("山脚", "从厚实的山脚读起，初爻取有形的土石。", .45f, .86f),
            new Observation("山腹", "山势往上仍是坚实的岩层，中爻与初爻一样取阴。", .52f, .60f),
            new Observation("峰顶之上", "山体在峰顶收住，再往上就是清空。最上面的一爻取阳。", .59f, .15f)),
        new TrigramLesson(8, "地", "kun", "俯看大地", "从表土到深处，层层都是地",
            "从裸露的土层看回地表，目光遇到的始终是可以承载万物的土地。这幅图从三个位置读同一种厚实。",
            new Observation("底层土", "先看最低处的土层，有形而厚重，初爻取阴。", .48f, .83f),
            new Observation("中层土", "向上经过的仍是泥土，中爻也取阴。", .44f, .55f),
            new Observation("地表", "到最上方，仍是可供草木扎根的土地。三个阴爻一起读作坤。", .53f, .26f))
    };

}
