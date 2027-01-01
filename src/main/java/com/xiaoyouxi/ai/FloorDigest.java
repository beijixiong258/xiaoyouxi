package com.xiaoyouxi.ai;

import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

/** 本地生成楼报，未来可将同一组公开统计交给 ChatClient 润色。 */
@Component
public class FloorDigest {
    private final PromptTemplate report = new PromptTemplate(
            "楼里住着 {residents} 位朋友，眼下 {online} 人在线。{scene}{company}");

    public String render(int residents, int online, int visiting, boolean night, boolean rain, boolean cats) {
        String scene = (night ? "楼道已经熄灯，桌上还亮着小灯。" : "走廊里亮堂堂的。")
                + (rain ? "窗外正在下雨。" : "");
        String company = visiting > 0 ? "有 " + visiting + " 位朋友在串门。"
                : (cats ? "走廊上来了一群橘猫。" : "橘猫正在走廊上散步。");
        return report.render(Map.of("residents", residents, "online", online, "scene", scene, "company", company));
    }
}
