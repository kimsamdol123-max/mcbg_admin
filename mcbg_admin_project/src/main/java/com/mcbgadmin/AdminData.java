package com.mcbgadmin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 등록된 경기 관리자 목록. 오버월드 데이터 폴더에 저장되어 서버 재시작 후에도 유지된다. */
public class AdminData extends SavedData {
    private static final String NAME = "mcbg_admin_managers";

    private final Map<UUID, String> managers = new LinkedHashMap<>();

    public static AdminData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(AdminData::load, AdminData::new, NAME);
    }

    public static AdminData load(CompoundTag tag) {
        AdminData data = new AdminData();
        ListTag list = tag.getList("managers", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            if (e.hasUUID("uuid")) {
                data.managers.put(e.getUUID("uuid"), e.getString("name"));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, String> en : managers.entrySet()) {
            CompoundTag e = new CompoundTag();
            e.putUUID("uuid", en.getKey());
            e.putString("name", en.getValue());
            list.add(e);
        }
        tag.put("managers", list);
        return tag;
    }

    public boolean contains(UUID id) {
        return managers.containsKey(id);
    }

    /** @return 새로 추가되었으면 true, 이미 등록되어 있었으면 false */
    public boolean add(UUID id, String name) {
        boolean isNew = !managers.containsKey(id);
        managers.put(id, name);
        setDirty();
        return isNew;
    }

    /** @return 제거되었으면 true */
    public boolean removeByName(String name) {
        UUID target = null;
        for (Map.Entry<UUID, String> en : managers.entrySet()) {
            if (en.getValue().equalsIgnoreCase(name)) {
                target = en.getKey();
                break;
            }
        }
        if (target == null) {
            return false;
        }
        managers.remove(target);
        setDirty();
        return true;
    }

    public List<String> names() {
        return new ArrayList<>(managers.values());
    }
}
