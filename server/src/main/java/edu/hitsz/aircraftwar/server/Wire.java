package edu.hitsz.aircraftwar.server;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

final class Wire {
    static final int BATTLE_DIFFICULTY = 2;

    private Wire() {}

    static JsonObject parse(String line) {
        return JsonParser.parseString(line).getAsJsonObject();
    }

    static String text(JsonObject data, String key) {
        if (!(data.get(key) instanceof JsonPrimitive value) || !value.isString()) {
            throw new IllegalArgumentException(key);
        }
        return value.getAsString();
    }

    static int integer(JsonObject data, String key, int min, int max) {
        if (!(data.get(key) instanceof JsonPrimitive value) || !value.isNumber()) {
            throw new IllegalArgumentException(key);
        }
        int number = value.getAsBigDecimal().intValueExact();
        if (number < min || number > max) throw new IllegalArgumentException(key);
        return number;
    }

    static String name(JsonObject data) {
        String name = text(data, "name").strip();
        if (name.isEmpty() || name.codePointCount(0, name.length()) > 32
                || name.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("name");
        }
        return name;
    }

    static JsonObject message(String type) {
        var data = new JsonObject();
        data.addProperty("type", type);
        return data;
    }
}
