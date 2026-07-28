package com.github.ltprc.gamepal.util;

import java.io.File;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.file.Files;
import java.util.regex.Pattern;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

public class ContentUtil {

    private ContentUtil() {}

    private static final Pattern INTEGER_PATTERN = Pattern.compile("^-?\\d+$");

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
        return INTEGER_PATTERN.matcher(str).matches();
    }
}
