package dev.skiddy.discord.discordipc;

import com.google.gson.JsonObject;

public record Packet(Opcode opcode, JsonObject data) {
}
