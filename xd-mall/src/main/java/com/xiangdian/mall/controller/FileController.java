package com.xiangdian.mall.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.xiangdian.mall.common.BizException;
import com.xiangdian.mall.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 图片上传：POST /files/images（multipart/form-data，file + bizType=PRODUCT）
 * 文件保存到 xd.upload-dir，返回可访问的 url（/api/v1/uploads/xxx）
 */
@Tag(name = "06 文件上传")
@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
public class FileController {

    @Value("${xd.upload-dir:./uploads}")
    private String uploadDir;

    @Operation(summary = "上传图片")
    @PostMapping("/images")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file,
                                             @RequestParam(required = false, defaultValue = "PRODUCT") String bizType,
                                             HttpServletRequest request) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BizException(40000, "上传文件为空");
        }
        String original = file.getOriginalFilename();
        String ext = "";
        if (original != null && original.contains(".")) {
            ext = original.substring(original.lastIndexOf('.'));
        }
        String fileName = UUID.randomUUID().toString().replace("-", "") + ext;
        File dir = new File(uploadDir).getAbsoluteFile();
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BizException(50001, "创建上传目录失败");
        }
        file.transferTo(new File(dir, fileName));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("fileId", System.currentTimeMillis());
        data.put("url", request.getContextPath() + "/uploads/" + fileName);
        return Result.ok(data);
    }
}
