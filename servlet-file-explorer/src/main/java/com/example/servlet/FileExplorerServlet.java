package com.example.servlet;

import java.io.*;
import java.nio.file.*;
import java.text.SimpleDateFormat;
import java.util.*;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

@WebServlet("/explorer")
public class FileExplorerServlet extends HttpServlet {

    private static final String BASE_PATH = System.getProperty("user.home");

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String pathParam = request.getParameter("path");
        String currentPath;

        if (pathParam == null || pathParam.isEmpty()) {
            currentPath = BASE_PATH;
        } else {
            Path requestedPath = Paths.get(pathParam).normalize();
            Path basePathObj = Paths.get(BASE_PATH).normalize();

            if (!requestedPath.startsWith(basePathObj)) {
                currentPath = BASE_PATH;
            } else {
                currentPath = requestedPath.toString();
            }
        }

        File currentDir = new File(currentPath);

        if (!currentDir.exists() || !currentDir.isDirectory()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Directory not found");
            return;
        }

        File[] files = currentDir.listFiles();
        List<FileItem> fileList = new ArrayList<>();

        if (files != null) {
            Arrays.sort(files, (f1, f2) -> {
                if (f1.isDirectory() && !f2.isDirectory()) return -1;
                if (!f1.isDirectory() && f2.isDirectory()) return 1;
                return f1.getName().compareToIgnoreCase(f2.getName());
            });

            for (File file : files) {
                FileItem item = new FileItem();
                item.setName(file.getName());
                item.setPath(file.getAbsolutePath());
                item.setDirectory(file.isDirectory());

                if (!file.isDirectory()) {
                    item.setSize(formatFileSize(file.length()));
                } else {
                    item.setSize("-");
                }

                item.setLastModified(formatDate(file.lastModified()));
                fileList.add(item);
            }
        }

        request.setAttribute("currentPath", currentPath);
        request.setAttribute("parentPath", getParentPath(currentPath));
        request.setAttribute("files", fileList);
        request.setAttribute("currentTime", new SimpleDateFormat("dd.MM.yyyy HH:mm:ss").format(new Date()));

        request.getRequestDispatcher("/WEB-INF/explorer.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String filePath = request.getParameter("download");

        if (filePath != null && !filePath.isEmpty()) {
            File file = new File(filePath);
            Path filePathObj = Paths.get(filePath).normalize();
            Path basePathObj = Paths.get(BASE_PATH).normalize();

            if (file.exists() && !file.isDirectory() && filePathObj.startsWith(basePathObj)) {
                response.setContentType(getContentType(file.getName()));
                response.setHeader("Content-Disposition", "attachment; filename=\"" +
                        new String(file.getName().getBytes("UTF-8"), "ISO-8859-1") + "\"");

                try (FileInputStream fis = new FileInputStream(file);
                     OutputStream os = response.getOutputStream()) {
                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    while ((bytesRead = fis.read(buffer)) != -1) {
                        os.write(buffer, 0, bytesRead);
                    }
                }
            } else {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        }
    }

    private String getParentPath(String path) {
        File file = new File(path);
        String parent = file.getParent();
        return parent != null ? parent : "";
    }

    private String formatFileSize(long size) {
        if (size < 1024) return size + " B";
        if (size < 1024 * 1024) return String.format("%.1f KB", size / 1024.0);
        if (size < 1024 * 1024 * 1024) return String.format("%.1f MB", size / (1024.0 * 1024));
        return String.format("%.1f GB", size / (1024.0 * 1024 * 1024));
    }

    private String formatDate(long timestamp) {
        return new SimpleDateFormat("dd.MM.yyyy HH:mm:ss").format(new Date(timestamp));
    }

    private String getContentType(String fileName) {
        if (fileName.endsWith(".txt")) return "text/plain";
        if (fileName.endsWith(".pdf")) return "application/pdf";
        if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) return "image/jpeg";
        if (fileName.endsWith(".png")) return "image/png";
        if (fileName.endsWith(".html") || fileName.endsWith(".htm")) return "text/html";
        return "application/octet-stream";
    }

    public static class FileItem {
        private String name;
        private String path;
        private boolean isDirectory;
        private String size;
        private String lastModified;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getPath() { return path; }
        public void setPath(String path) { this.path = path; }
        public boolean isDirectory() { return isDirectory; }
        public void setDirectory(boolean directory) { isDirectory = directory; }
        public String getSize() { return size; }
        public void setSize(String size) { this.size = size; }
        public String getLastModified() { return lastModified; }
        public void setLastModified(String lastModified) { this.lastModified = lastModified; }
    }
}