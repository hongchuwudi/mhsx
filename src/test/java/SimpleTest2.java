import java.io.File;

public class SimpleTest2 {
    public static void main(String[] args) {
        File file = new File("D:\\02_SFdate\\nexus-maven-repository-index");

        System.out.println("=== 文件信息 ===");
        System.out.println("名称: " + file.getName());
        System.out.println("路径: " + file.getAbsolutePath());
        System.out.println("大小: " + (file.length() / 1024 / 1024 / 1024) + " GB");
        System.out.println("可读: " + file.canRead());
        System.out.println("可写: " + file.canWrite());

        // 尝试读取文件头判断类型
        System.out.println("\n=== 文件类型检测 ===");
        try (java.io.FileInputStream fis = new java.io.FileInputStream(file)) {
            byte[] header = new byte[4];
            int read = fis.read(header);

            System.out.print("文件头(16进制): ");
            for (int i = 0; i < read; i++) {
                System.out.printf("%02X ", header[i]);
            }
            System.out.println();

            // 常见文件类型判断
            if (header[0] == 0x1F && header[1] == (byte)0x8B) {
                System.out.println("类型: GZIP压缩文件");
            } else if (header[0] == 'P' && header[1] == 'K') {
                System.out.println("类型: ZIP文件");
            } else {
                System.out.println("类型: 可能是二进制索引文件");
            }

        } catch (Exception e) {
            System.out.println("读取失败: " + e.getMessage());
        }
    }
}