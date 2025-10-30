package storage;

import java.util.List;

public class ParsedCommand {
    public List<String> parts;
    public long byteLength;

    public ParsedCommand(List<String> parts, long byteLength) {
        this.parts = parts;
        this.byteLength = byteLength;
    }

    public List<String> getParts() {
        return this.parts;
    }

    public long getByteLength() {
        return this.byteLength;
    }
}
