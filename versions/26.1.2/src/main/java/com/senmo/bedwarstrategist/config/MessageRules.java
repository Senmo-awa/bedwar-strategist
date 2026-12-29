package com.senmo.bedwarstrategist.config;

import java.util.ArrayList;
import java.util.List;

/**
 * 快捷消息的默认内容与纯数据处理规则。
 *
 * <p>这里刻意不依赖任何 Minecraft 类，方便进行单元测试，也保证配置读写的确定性。</p>
 */
public final class MessageRules {
    public static final int LIST_SIZE = 9;
    public static final int MAX_MESSAGE_LENGTH = 256;

    public static final List<String> DEFAULT_LIST_1 = List.of(
            "快速回防",
            "控制钻岛",
            "控制中岛",
            "进攻敌方",
            "小心偷袭",
            "搭建道路",
            "升级装备",
            "避免交战",
            "加固防线"
    );

    public static final List<String> DEFAULT_LIST_2 = List.of(
            "谢谢",
            "回来",
            "跟着我",
            "分头行动",
            "我去守家",
            "等我一下",
            "没问题",
            "对不起",
            "一起上"
    );

    private MessageRules() {
    }

    /**
     * 清洗一条消息：合并控制字符、去掉首尾空白、限制在聊天栏允许的 256 个字符内。
     */
    public static String sanitize(String raw) {
        if (raw == null) {
            return "";
        }

        StringBuilder builder = new StringBuilder(raw.length());
        boolean lastWasSpace = false;
        for (int i = 0; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            if (ch == ' ' || ch == '\n' || ch == '\r' || ch == '\t') {
                if (!lastWasSpace) {
                    builder.append(' ');
                    lastWasSpace = true;
                }
            } else if (!Character.isISOControl(ch)) {
                builder.append(ch);
                lastWasSpace = false;
            }
        }

        return truncate(builder.toString().strip(), MAX_MESSAGE_LENGTH);
    }

    /**
     * 按 UTF-16 长度截断，但不会把代理对（例如 emoji）劈成两半。
     */
    public static String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }

        if (value.length() <= maxLength) {
            return value;
        }

        if (maxLength <= 0) {
            return "";
        }

        int end = maxLength;
        if (Character.isHighSurrogate(value.charAt(end - 1))) {
            end--;
        }

        return value.substring(0, end);
    }

    /**
     * 把任意长度的列表整理成固定 9 项：不足补空，超出截断，每项都经过清洗。
     */
    public static List<String> normalizeList(List<String> source, List<String> fallback) {
        List<String> result = new ArrayList<>(LIST_SIZE);
        if (source == null) {
            for (int i = 0; i < LIST_SIZE; i++) {
                result.add(i < fallback.size() ? sanitize(fallback.get(i)) : "");
            }
            return result;
        }

        for (int i = 0; i < LIST_SIZE; i++) {
            result.add(i < source.size() ? sanitize(source.get(i)) : "");
        }
        return result;
    }

    public static List<String> defaultsFor(int listId) {
        return listId == 2 ? DEFAULT_LIST_2 : DEFAULT_LIST_1;
    }

    /**
     * 以斜杠开头且斜杠后还有内容时，作为指令发送；否则作为普通聊天发送。
     */
    public static boolean isCommand(String message) {
        return message != null && message.startsWith("/") && !message.substring(1).isBlank();
    }

    /**
     * 判断消息是否有可发送内容。单独的 "/" 不算有效内容。
     */
    public static boolean isSendable(String message) {
        String clean = sanitize(message);
        return !clean.isEmpty() && !(clean.startsWith("/") && clean.substring(1).isBlank());
    }
}
