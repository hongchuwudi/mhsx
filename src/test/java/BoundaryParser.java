import java.io.*;

public class BoundaryParser {
    public static void main(String[] args) throws IOException {
        File file = new File("D:\\02_SFdate\\nexus-maven-repository-index");

        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            long position = 20;
            int goodCount = 0;

            while (position < raf.length() && goodCount < 30) {
                raf.seek(position);

                // 读取并分析记录
                String record = readCompleteRecord(raf);
                if (record != null && isValidCompleteRecord(record)) {
                    goodCount++;
                    System.out.println("完整记录 " + goodCount + ": " + record);
                    parseRecord(record);
                }

                // 前进到下一个可能的位置
                position += 100;
            }
        }
    }

    static String readCompleteRecord(RandomAccessFile raf) throws IOException {
        byte[] buffer = new byte[300];
        int read = raf.read(buffer);
        if (read == -1) return null;

        // 寻找包含完整Maven坐标的模式
        for (int i = 0; i < read - 50; i++) {
            if (isRecordStart(buffer, i)) {
                return extractRecord(buffer, i, 200);
            }
        }
        return null;
    }

    static boolean isRecordStart(byte[] buffer, int start) {
        // 检查是否以 groupId|artifactId| 开头
        int firstPipe = findPipe(buffer, start);
        if (firstPipe == -1) return false;

        int secondPipe = findPipe(buffer, firstPipe + 1);
        if (secondPipe == -1) return false;

        // 检查groupId和artifactId是否合理
        String groupId = extractField(buffer, start, firstPipe);
        String artifactId = extractField(buffer, firstPipe + 1, secondPipe);

        return isValidGroupId(groupId) && isValidArtifactId(artifactId);
    }

    static boolean isValidGroupId(String str) {
        return str.length() > 1 &&
                !str.matches(".*\\d{10,}.*") && // 不包含长数字
                !str.matches("^\\d+$");         // 不是纯数字
    }

    static boolean isValidArtifactId(String str) {
        return str.length() > 1 &&
                !str.matches(".*\\d{10,}.*") &&
                !str.matches("^\\d+$");
    }

    static int findPipe(byte[] buffer, int start) {
        for (int i = start; i < buffer.length; i++) {
            if (buffer[i] == '|') return i;
            if (buffer[i] == 0) return -1;
        }
        return -1;
    }

    static String extractField(byte[] buffer, int start, int end) {
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < end && i < buffer.length; i++) {
            byte b = buffer[i];
            if (b == 0) break;
            sb.append((char) b);
        }
        return sb.toString();
    }

    static String extractRecord(byte[] buffer, int start, int maxLength) {
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < buffer.length && i < start + maxLength; i++) {
            byte b = buffer[i];
            if (b == 0) break;
            sb.append((char) b);
        }
        return sb.toString();
    }

    static boolean isValidCompleteRecord(String record) {
        String[] parts = record.split("\\|");
        return parts.length >= 3 &&
                isValidGroupId(parts[0]) &&
                isValidArtifactId(parts[1]);
    }

    static void parseRecord(String record) {
        String[] parts = record.split("\\|");
        System.out.println("  GroupId: " + parts[0]);
        System.out.println("  ArtifactId: " + parts[1]);
        System.out.println("  Version: " + parts[2]);
        if (parts.length > 3) {
            System.out.println("  Classifier: " + parts[3]);
        }
        if (parts.length > 4) {
            System.out.println("  Packaging: " + parts[4]);
        }
        System.out.println();
    }
}