package com.github.ltprc.gamepal.util;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.file.Files;
import java.util.regex.Pattern;

import javax.servlet.http.HttpServletRequest;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

public class ContentUtil {

    private ContentUtil() {}

    public static JSONObject request2JSONObject(HttpServletRequest request) throws IOException {
        try (BufferedReader br = request.getReader()) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
            JSONObject req = JSON.parseObject(sb.toString());
            return req.getJSONObject("body");
        }
    }

    public static JSONObject generateRst() {
        JSONObject rst = new JSONObject();
        rst.put("code", ErrorUtil.CODE_SUCCESS);
        return rst;
    }

    public static JSONObject jsonFile2JSONObject(String filePath) {
        try (Reader reader = new InputStreamReader(
                Files.newInputStream(new File(filePath).toPath()), "utf-8")) {
            StringBuilder sb = new StringBuilder();
            int ch;
            while ((ch = reader.read()) != -1) {
                sb.append((char) ch);
            }
            return (JSONObject) JSONObject.parse(sb.toString());
        } catch (Exception ex) {
            ex.printStackTrace();
            return null;
        }
    }

    public static JSONArray jsonFile2JSONArray(String filePath) {
        try (Reader reader = new InputStreamReader(
                Files.newInputStream(new File(filePath).toPath()), "utf-8")) {
            StringBuilder sb = new StringBuilder();
            int ch;
            while ((ch = reader.read()) != -1) {
                sb.append((char) ch);
            }
            return (JSONArray) JSONArray.parse(sb.toString());
        } catch (Exception ex) {
            ex.printStackTrace();
            return null;
        }
    }

    public static boolean isInteger(String str) {
        Pattern pattern = Pattern.compile("^-?\\d+$");
        return pattern.matcher(str).matches();
    }
}
