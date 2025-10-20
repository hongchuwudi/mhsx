

import java.io.*;

public class PreciseParser {
    public static void main(String[] args) throws IOException {
        File file = new File("D:\\02_SFdate\\nexus-maven-repository-index");

        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            // 从之前找到 "yom" 的位置开始
            raf.seek(20); // 跳过文件头

            // 读取并解析记录结构
            parseRecordStructure(raf);
        }
    }

    static void parseRecordStructure(RandomAccessFile raf) throws IOException {
        int count = 0;
        long position = 20;

        while (position < raf.length() && count < 20) {
            // 尝试不同的解析方式
            String record = tryParseRecord(raf, position);
            if (record != null && record.contains(".")) { // 包含点号，可能是groupId
                count++;
                System.out.println("记录 " + count + " 在位置 " + position + ":");
                System.out.println("  " + record);

                // 如果有 | 分隔符，解析字段
                if (record.contains("|")) {
                    String[] parts = record.split("\\|");
                    for (int i = 0; i < parts.length; i++) {
                        if (!parts[i].trim().isEmpty()) {
                            System.out.println("    字段" + i + ": " + parts[i].trim());
                        }
                    }
                }
            }

            position += 100; // 每次前进100字节尝试
        }
    }

    static String tryParseRecord(RandomAccessFile raf, long position) throws IOException {
        raf.seek(position);
        byte[] buffer = new byte[200];
        int read = raf.read(buffer);

        // 提取可打印字符
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < read; i++) {
            byte b = buffer[i];
            if (b >= 32 && b <= 126) {
                sb.append((char) b);
            } else if (sb.length() > 0) {
                // 遇到非打印字符，如果已经有内容就返回
                String result = sb.toString();
                if (result.length() > 5) return result;
                sb.setLength(0);
            }
        }

        return sb.length() > 5 ? sb.toString() : null;
    }
}