package com.movie.system.controller.admin;

import com.movie.system.common.Result;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/posters")
public class PosterController {

    private static final String UPLOAD_DIR = "./posters/";

    @PostMapping("/upload")
    public Result<String> uploadPoster(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return Result.badRequest("请选择文件");
        }

        String originalName = file.getOriginalFilename();
        String ext = "";
        if (originalName != null && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf("."));
        }
        String filename = UUID.randomUUID().toString() + ext;

        try {
            Path uploadPath = Paths.get(UPLOAD_DIR);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            Path targetPath = Objects.requireNonNull(uploadPath.resolve(filename), "文件路径不能为空");
            file.transferTo(targetPath);
            return Result.success("/posters/" + filename);
        } catch (IOException e) {
            return Result.serverError("上传失败：" + e.getMessage());
        }
    }
}
