import os, struct, sys

base = sys.argv[1] if len(sys.argv) > 1 else 'app/src/main/cpp/shaders'
out = sys.argv[2] if len(sys.argv) > 2 else 'app/src/main/cpp/vk_shaders.h'
items = [('g_obj_vs', 'obj.vert.spv'), ('g_obj_fs', 'obj.frag.spv'), ('g_floor_fs', 'floor.frag.spv'), ('g_bg_vs', 'bg.vert.spv'), ('g_bg_fs', 'bg.frag.spv'), ('g_surf_vs', 'surf.vert.spv'), ('g_surf_fs', 'surf.frag.spv'), ('g_inst_vs', 'inst.vert.spv'), ('g_inst_fs', 'inst.frag.spv')]
lines = ['#ifndef RIME_VK_SHADERS_H', '#define RIME_VK_SHADERS_H', '']
for name, fn in items:
    data = open(os.path.join(base, fn), 'rb').read()
    words = struct.unpack('<%dI' % (len(data) // 4), data)
    lines.append('static const unsigned int %s_len = %d;' % (name, len(data)))
    lines.append('static const unsigned int %s[] = {' % name)
    for i in range(0, len(words), 8):
        lines.append('    ' + ', '.join('0x%08xu' % w for w in words[i:i + 8]) + ',')
    lines.append('};')
    lines.append('')
lines.append('#endif')
open(out, 'w').write('\n'.join(lines) + '\n')
print('wrote', out)
