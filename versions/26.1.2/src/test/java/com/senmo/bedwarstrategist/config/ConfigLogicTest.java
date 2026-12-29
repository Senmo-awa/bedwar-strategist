package com.senmo.bedwarstrategist.config;

import com.senmo.bedwarstrategist.chat.QuickChatController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.mojang.blaze3d.platform.InputConstants;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigLogicTest {
    @Test
    void defaultListsMatchTheRequestedNineEntries() {
        assertEquals(List.of("快速回防", "控制钻岛", "控制中岛", "进攻敌方", "小心偷袭", "搭建道路", "升级装备", "避免交战", "加固防线"),
                MessageRules.DEFAULT_LIST_1);
        assertEquals(List.of("谢谢", "回来", "跟着我", "分头行动", "我去守家", "等我一下", "没问题", "对不起", "一起上"),
                MessageRules.DEFAULT_LIST_2);

        StrategistConfig config = new StrategistConfig();
        assertEquals(9, config.list1.size());
        assertEquals(9, config.list2.size());
        assertEquals("快速回防", config.messageAt(1, 0));
        assertEquals("一起上", config.messageAt(2, 8));
        assertEquals("", config.messageAt(1, 9));
    }

    @Test
    void sanitizeRemovesControlCharactersAndTrims() {
        assertEquals("快速 回防", MessageRules.sanitize("  快速\n回防\t "));
        assertEquals("a b", MessageRules.sanitize("a\r\nb"));
        assertEquals("", MessageRules.sanitize(" \n\t "));
        assertEquals("", MessageRules.sanitize(null));
    }

    @Test
    void truncateNeverSplitsSurrogatePairs() {
        String text = "a".repeat(255) + "😀";
        String truncated = MessageRules.truncate(text, 256);
        assertEquals(255, truncated.length());
        assertEquals("a".repeat(256), MessageRules.truncate("a".repeat(300), 256));
        assertEquals("", MessageRules.truncate("abc", 0));
        assertEquals("", MessageRules.truncate("ab", -5));
    }

    @Test
    void normalizeListPadsAndTruncatesToNine() {
        List<String> source = new ArrayList<>(List.of(" 一 ", "二\n", "三"));
        List<String> normalized = MessageRules.normalizeList(source, MessageRules.DEFAULT_LIST_1);
        assertEquals(9, normalized.size());
        assertEquals("一", normalized.get(0));
        assertEquals("二", normalized.get(1));
        assertEquals("三", normalized.get(2));
        assertEquals("", normalized.get(3));

        List<String> longSource = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            longSource.add("m" + i);
        }
        List<String> cut = MessageRules.normalizeList(longSource, MessageRules.DEFAULT_LIST_1);
        assertEquals(9, cut.size());
        assertEquals("m8", cut.get(8));

        List<String> fromNull = MessageRules.normalizeList(null, MessageRules.DEFAULT_LIST_2);
        assertEquals(MessageRules.DEFAULT_LIST_2, fromNull);
    }

    @Test
    void commandDetection() {
        assertTrue(MessageRules.isCommand("/team 快速回防"));
        assertTrue(MessageRules.isSendable("/team 快速回防"));
        assertFalse(MessageRules.isCommand("快速回防"));
        assertTrue(MessageRules.isSendable("快速回防"));
        assertFalse(MessageRules.isSendable("/"));
        assertFalse(MessageRules.isSendable("   "));
        assertFalse(MessageRules.isSendable(""));
    }

    @Test
    void automaticPositionIsRightEdgeAndVerticallyCentered() {
        int width = 640;
        int height = 360;
        assertEquals(width - HudLayout.PANEL_WIDTH - HudLayout.EDGE_MARGIN, HudLayout.resolveX(HudLayout.AUTO, width));
        assertEquals((height - HudLayout.PANEL_HEIGHT) / 2, HudLayout.resolveY(HudLayout.AUTO, height));
        assertEquals((240 - HudLayout.PANEL_HEIGHT) / 2, HudLayout.resolveY(HudLayout.AUTO, 240));
    }

    @Test
    void explicitPositionIsClampedInsideScreen() {
        assertEquals(HudLayout.resolveX(HudLayout.AUTO, 640), HudLayout.resolveX(-50, 640));
        assertEquals(HudLayout.maxX(640), HudLayout.resolveX(9999, 640));
        assertEquals(123, HudLayout.resolveX(123, 640));
        assertEquals(0, HudLayout.resolveY(0, 360));
        assertEquals(HudLayout.maxY(360), HudLayout.resolveY(9999, 360));
        assertEquals(45, HudLayout.resolveY(45, 360));
        assertEquals(0, HudLayout.maxX(100));
        assertEquals(0, HudLayout.resolveX(HudLayout.AUTO, 100));
    }

    @Test
    void saveAndLoadRoundTrip(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("nested").resolve("bedwar-strategist.json");
        StrategistConfig original = new StrategistConfig();
        original.x = 123;
        original.y = 45;
        original.list1.set(0, "/team 快速回防");
        original.list2.set(8, "");

        original.save(file);
        assertTrue(Files.exists(file));
        assertFalse(Files.exists(file.resolveSibling("bedwar-strategist.json.tmp")));

        StrategistConfig loaded = StrategistConfig.load(file);
        assertEquals(123, loaded.x);
        assertEquals(45, loaded.y);
        assertEquals("/team 快速回防", loaded.list1.get(0));
        assertEquals("", loaded.list2.get(8));
        assertEquals(MessageRules.DEFAULT_LIST_1.get(1), loaded.list1.get(1));

        String json = Files.readString(file, StandardCharsets.UTF_8);
        assertTrue(json.contains("快速回防"), "中文应保持可读，不应被转义成 \\uXXXX");
        assertTrue(json.contains("\"configVersion\": 1"));

        // 覆盖保存：在 Windows 上验证原子替换已有文件也能正常工作。
        original.x = 200;
        original.save(file);
        assertEquals(200, StrategistConfig.load(file).x);
        assertFalse(Files.exists(file.resolveSibling("bedwar-strategist.json.tmp")));
    }

    @Test
    void malformedJsonFallsBackToDefaults(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("bedwar-strategist.json");
        Files.writeString(file, "{ this is not json", StandardCharsets.UTF_8);

        StrategistConfig fallback = StrategistConfig.load(file);
        assertEquals(HudLayout.AUTO, fallback.x);
        assertEquals(HudLayout.AUTO, fallback.y);
        assertEquals(MessageRules.DEFAULT_LIST_1, fallback.list1);
        assertEquals(MessageRules.DEFAULT_LIST_2, fallback.list2);
    }

    @Test
    void missingAndShortFieldsAreNormalized(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("bedwar-strategist.json");
        Files.writeString(file, """
                {
                  "x": 50,
                  "y": -9,
                  "list1": ["甲", "乙"]
                }
                """, StandardCharsets.UTF_8);

        StrategistConfig loaded = StrategistConfig.load(file);
        assertEquals(50, loaded.x);
        assertEquals(HudLayout.AUTO, loaded.y);
        assertEquals(9, loaded.list1.size());
        assertEquals("甲", loaded.list1.get(0));
        assertEquals("乙", loaded.list1.get(1));
        assertEquals("", loaded.list1.get(2));
        assertEquals(MessageRules.DEFAULT_LIST_2, loaded.list2);
    }

    @Test
    void missingFileUsesDefaults(@TempDir Path tempDir) {
        StrategistConfig loaded = StrategistConfig.load(tempDir.resolve("does-not-exist.json"));
        assertEquals(HudLayout.AUTO, loaded.x);
        assertEquals(HudLayout.AUTO, loaded.y);
        assertEquals(MessageRules.DEFAULT_LIST_1, loaded.list1);
        assertEquals(MessageRules.DEFAULT_LIST_2, loaded.list2);
    }

    @Test
    void numberKeysMapToZeroBasedSlots() {
        assertEquals(0, QuickChatController.digitIndex(InputConstants.KEY_1));
        assertEquals(8, QuickChatController.digitIndex(InputConstants.KEY_9));
        assertEquals(0, QuickChatController.digitIndex(InputConstants.KEY_NUMPAD1));
        assertEquals(8, QuickChatController.digitIndex(InputConstants.KEY_NUMPAD9));
        assertEquals(-1, QuickChatController.digitIndex(InputConstants.KEY_0));
        assertEquals(-1, QuickChatController.digitIndex(InputConstants.KEY_A));
        assertEquals(-1, QuickChatController.digitIndex(InputConstants.KEY_ESCAPE));
    }

    @Test
    void togglingListsSwitchesAndCloses() {
        QuickChatController.close();
        assertEquals(QuickChatController.NONE, QuickChatController.getActiveList());

        QuickChatController.toggle(QuickChatController.LIST_1);
        assertEquals(QuickChatController.LIST_1, QuickChatController.getActiveList());
        assertTrue(QuickChatController.isActive());

        QuickChatController.toggle(QuickChatController.LIST_2);
        assertEquals(QuickChatController.LIST_2, QuickChatController.getActiveList());

        QuickChatController.toggle(QuickChatController.LIST_2);
        assertEquals(QuickChatController.NONE, QuickChatController.getActiveList());
        assertFalse(QuickChatController.isActive());

        QuickChatController.toggle(99);
        assertEquals(QuickChatController.NONE, QuickChatController.getActiveList());
    }
}
