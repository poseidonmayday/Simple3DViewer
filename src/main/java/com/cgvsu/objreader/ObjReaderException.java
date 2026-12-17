package com.cgvsu.objreader;

public class ObjReaderException extends IllegalArgumentException {
    public ObjReaderException(String errorMessage, int lineInd) {
        super("Error parsing OBJ file on line: " + lineInd + ". " + errorMessage);
    }
}