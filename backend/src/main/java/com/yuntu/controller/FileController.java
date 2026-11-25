package com.yuntu.controller;

import com.yuntu.common.BizException;
import com.yuntu.common.LoginUser;
import com.yuntu.common.Result;
import com.yuntu.entity.SysFile;
import com.yuntu.mapper.SysFileMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 通用文件上传（需求文档 5.2 /api/file/upload）
 *
 * 安全约束（需求 6）：只允许图片扩展名，校验 MIME；文件名用 UUID 重命名，杜绝路径穿越；
 * 落盘到项目根 uploads/upload/yyyyMM/，数据库只存相对路径 /uploads/...。
 */
@RestController
public class FileController {

    private static final List<String> ALLOW = Arrays.asList("jpg", "jpeg", "png", "webp", "gif", "bmp");
    private static final List<String> MIME_ALLOW = Arrays.asList("image/jpeg", "image/png", "image/webp", "image/gif", "image/bmp");

    @Value("${app.upload-path}")
    private String uploadPath;

    @Resource
    private SysFileMapper fileMapper;

    @PostMapping("/api/file/upload")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file,
                                              @RequestParam(required = false) String bizType) {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "请选择要上传的文件");
        }
        String origin = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String ext = origin.contains(".") ? origin.substring(origin.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!ALLOW.contains(ext)) {
            throw new BizException(400, "只支持 jpg / png / webp / gif / bmp 图片");
        }
        String mime = file.getContentType();
        if (mime != null && !MIME_ALLOW.contains(mime.toLowerCase())) {
            throw new BizException(400, "文件类型不合法");
        }
        String month = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        String name = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        File dir = new File(uploadPath, "upload/" + month);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BizException(500, "上传目录创建失败");
        }
        File dest = new File(dir, name);
        try {
            file.transferTo(dest);
        } catch (Exception e) {
            throw new BizException(500, "文件保存失败：" + e.getMessage());
        }
        String url = "/uploads/upload/" + month + "/" + name;

        SysFile f = new SysFile();
        f.setBizType(bizType == null || bizType.isBlank() ? "common" : bizType);
        f.setOriginName(origin);
        f.setStoragePath(url);
        f.setFileSize(file.getSize());
        f.setMimeType(mime);
        f.setUploaderId(LoginUser.id());
        f.setCreateTime(LocalDateTime.now());
        fileMapper.insert(f);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("fileId", f.getId());
        out.put("url", url);
        out.put("name", origin);
        out.put("size", file.getSize());
        return Result.ok(out);
    }
}
