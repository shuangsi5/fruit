package com.fruittrade.engine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 水果搜索别名词典（纯计算，便于单测）。
 * 输入口语化叫法，返回原词 + 所有同义词，供 LIKE OR 查询使用。
 */
public final class SearchAliases {

    private static final Map<String, List<String>> GROUPS = new LinkedHashMap<>();

    static {
        GROUPS.put("车厘子", List.of("车厘子", "樱桃", "大樱桃"));
        GROUPS.put("樱桃", List.of("樱桃", "车厘子"));
        GROUPS.put("奇异果", List.of("奇异果", "猕猴桃"));
        GROUPS.put("猕猴桃", List.of("猕猴桃", "奇异果"));
        GROUPS.put("凤梨", List.of("凤梨", "菠萝"));
        GROUPS.put("菠萝", List.of("菠萝", "凤梨"));
        GROUPS.put("橙子", List.of("橙子", "脐橙", "果冻橙", "沃柑"));
        GROUPS.put("脐橙", List.of("脐橙", "橙子"));
        GROUPS.put("荔枝", List.of("荔枝"));
        GROUPS.put("草莓", List.of("草莓"));
    }

    private SearchAliases() {
    }

    /** 返回待匹配词列表（去重、保序）。 */
    public static List<String> expand(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        String kw = keyword.trim();
        List<String> result = new ArrayList<>();
        result.add(kw);
        for (Map.Entry<String, List<String>> e : GROUPS.entrySet()) {
            if (e.getValue().stream().anyMatch(word -> kw.contains(word) || word.contains(kw))) {
                for (String w : e.getValue()) {
                    if (!result.contains(w)) {
                        result.add(w);
                    }
                }
            }
        }
        return result;
    }
}
