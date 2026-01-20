package com.chatApp.enums;

import java.util.HashMap;
import java.util.Map;

public enum ExtensionType {
    
    PDF("application/pdf", ".pdf"),
    MSWORD("application/msword", ".doc"),
    DOCX("application/vnd.openxmlformats-officedocument.wordprocessingml.document", ".docx"),
    XLS("application/vnd.ms-excel", ".xls"),
    XLSX("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", ".xlsx"),
    PPT("application/vnd.ms-powerpoint", ".ppt"),
    PPTX("application/vnd.openxmlformats-officedocument.presentationml.presentation", ".pptx"),
    TEXT("text/plain", ".txt"),
    MD("text/markdown", ".md"),
    CSV("text/csv", ".csv"),
    ODT("application/vnd.oasis.opendocument.text", ".odt"); 

    private final String mimeType;
    private final String extension;
    private static final Map<String, String> all = new HashMap<>();

    private ExtensionType(String mimeType, String extension){
        this.mimeType = mimeType;
        this.extension = extension;
    }

    static{
        for(ExtensionType type: values()){
            all.put(type.mimeType, type.extension);
        }
    }

    public static String getType(String mimeType){ 
        return all.getOrDefault(mimeType, "unknown");
    }
}
