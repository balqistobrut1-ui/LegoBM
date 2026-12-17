#!/usr/bin/env python3
"""dx tidak bisa mendesugar lambda: ganti lambda di SDLAudioManager.java dengan loop biasa."""
import pathlib, re, sys
p = pathlib.Path(sys.argv[1]) / "org/libsdl/app/SDLAudioManager.java"
s = p.read_text()
for kind, arr in (("add", "addedDevices"), ("remove", "removedDevices")):
    s = s.replace(f"Arrays.stream({arr}).forEach(deviceInfo -> {kind}AudioDevice(deviceInfo.isSink(), deviceInfo.getId()));",
                  f"for (AudioDeviceInfo d : {arr}) {kind}AudioDevice(d.isSink(), d.getId());")
s, n = re.subn(r"return Arrays\.stream\(audioManager\.getDevices\(AudioManager\.(GET_DEVICES_\w+)\)\)\s*"
               r"\.filter\(deviceInfo -> deviceInfo\.getId\(\) == deviceId\)\s*\.findFirst\(\)\s*\.orElse\(null\);",
               r"for (AudioDeviceInfo d : audioManager.getDevices(AudioManager.\1)) if (d.getId() == deviceId) return d;\n            return null;", s)
s, m = re.subn(r"return Arrays\.stream\(audioManager\.getDevices\(AudioManager\.(GET_DEVICES_\w+)\)\)\.mapToInt\(AudioDeviceInfo::getId\)\.toArray\(\);",
               r"AudioDeviceInfo[] a = audioManager.getDevices(AudioManager.\1);\n            int[] ids = new int[a.length];\n            for (int i = 0; i < a.length; i++) ids[i] = a[i].getId();\n            return ids;", s)
assert (n, m) == (2, 2) and "->" not in s, (n, m)
p.write_text(s)
