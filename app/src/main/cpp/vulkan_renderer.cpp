#ifndef VK_OFFSCREEN_TEST
#define VK_USE_PLATFORM_ANDROID_KHR
#endif
#include <vulkan/vulkan.h>
#include <cmath>
#include <cstdint>
#include <cstdio>
#include <time.h>
#include <cstring>
#include <vector>

#ifdef VK_OFFSCREEN_TEST
#include <cstdlib>
#else
#include <jni.h>
#include <android/native_window.h>
#include <android/native_window_jni.h>
#include <android/log.h>
#define VKLOG(...) __android_log_print(ANDROID_LOG_INFO, "RimeVk", __VA_ARGS__)
#endif

#include "vk_shaders.h"

#ifndef VKLOG
#define VKLOG(...) do { } while (0)
#endif

static const int MAX_BRICKS = 64;
static const int MAX_PARTICLES = 256;
static const int SCENE_BRICK_OFF = 16;
static const int BRICK_STRIDE = 7;
static const int SCENE_PARTICLE_OFF = 16 + MAX_BRICKS * BRICK_STRIDE;
static const int SCENE_BASE = 16 + MAX_BRICKS * BRICK_STRIDE + MAX_PARTICLES * 8;
static const int MAX_SURFACES = 96;
static const int SURF_STRIDE = 16;
static const int SCENE_SURF_COUNT = SCENE_BASE;
static const int SCENE_SURF_OFF = SCENE_BASE + 16;
static const int SCENE_TAIL = SCENE_SURF_OFF + MAX_SURFACES * SURF_STRIDE;
static const int SCENE_FLOATS = SCENE_TAIL + 20;
static const int SURF_BOX = 0;
static const int SURF_SPHERE = 1;
static const int SURF_PLANE = 2;
static const int SURF_DISC = 3;
static const int MAX_FRAMES = 2;

struct Mesh {
    VkBuffer vb = VK_NULL_HANDLE;
    VkDeviceMemory vbMem = VK_NULL_HANDLE;
    VkBuffer ib = VK_NULL_HANDLE;
    VkDeviceMemory ibMem = VK_NULL_HANDLE;
    uint32_t count = 0;
};

struct ObjPC {
    float pos[4];
    float rot[16];
    float scale[4];
    float color[4];
    float params[4];
};

struct CameraUBO {
    float viewProj[16];
    float eye[4];
    float lPos[6][4];
    float lCol[6][4];
    float lInfo[4];
};

struct Ctx {
    int width = 0;
    int height = 0;
    int reqWidth = 0;
    int reqHeight = 0;
    int needRecreate = 0;
    std::vector<float> linesBuf;
#ifndef VK_OFFSCREEN_TEST
    ANativeWindow* window = nullptr;
    VkSurfaceKHR surface = VK_NULL_HANDLE;
    VkSwapchainKHR swapchain = VK_NULL_HANDLE;
    VkColorSpaceKHR colorSpace = VK_COLOR_SPACE_SRGB_NONLINEAR_KHR;
    uint32_t imageCount = 0;
    std::vector<VkImage> images;
    std::vector<VkImageView> imageViews;
    std::vector<VkFramebuffer> framebuffers;
    std::vector<VkSemaphore> renderDone;
    VkSemaphore imgAvail[MAX_FRAMES] = {};
    VkFence fences[MAX_FRAMES] = {};
    uint32_t frameSlot = 0;
#else
    VkImage colorImage = VK_NULL_HANDLE;
    VkDeviceMemory colorMem = VK_NULL_HANDLE;
    VkImageView colorView = VK_NULL_HANDLE;
    VkFramebuffer framebuffer = VK_NULL_HANDLE;
    VkBuffer readbackBuf = VK_NULL_HANDLE;
    VkDeviceMemory readbackMem = VK_NULL_HANDLE;
#endif
    VkInstance instance = VK_NULL_HANDLE;
    VkPhysicalDevice phys = VK_NULL_HANDLE;
    VkDevice device = VK_NULL_HANDLE;
    uint32_t queueFamily = 0;
    VkQueue queue = VK_NULL_HANDLE;
    VkFormat colorFormat = VK_FORMAT_R8G8B8A8_UNORM;
    VkFormat depthFormat = VK_FORMAT_D24_UNORM_S8_UINT;
    int reqSamples = 1;
    VkSampleCountFlagBits samples = VK_SAMPLE_COUNT_1_BIT;
    VkImage msaaColorImage = VK_NULL_HANDLE;
    VkDeviceMemory msaaColorMem = VK_NULL_HANDLE;
    VkImageView msaaColorView = VK_NULL_HANDLE;
    VkRenderPass renderPass = VK_NULL_HANDLE;
    VkDescriptorSetLayout setLayout = VK_NULL_HANDLE;
    VkPipelineLayout objLayout = VK_NULL_HANDLE;
    VkPipelineLayout bgLayout = VK_NULL_HANDLE;
    VkPipeline objPipe = VK_NULL_HANDLE;
    VkPipeline floorPipe = VK_NULL_HANDLE;
    VkPipeline bgPipe = VK_NULL_HANDLE;
    VkPipeline surfPipe = VK_NULL_HANDLE;
    VkPipeline instPipe = VK_NULL_HANDLE;
    VkPipeline instBlendPipe = VK_NULL_HANDLE;
    VkBuffer instVb = VK_NULL_HANDLE;
    VkDeviceMemory instMem = VK_NULL_HANDLE;
    void* instMapped = nullptr;
    VkDescriptorPool descPool = VK_NULL_HANDLE;
    VkDescriptorSet descSet = VK_NULL_HANDLE;
    VkBuffer cameraBuf = VK_NULL_HANDLE;
    VkDeviceMemory cameraMem = VK_NULL_HANDLE;
    void* cameraMapped = nullptr;
    VkPipeline curPipe = VK_NULL_HANDLE;
    VkBuffer curVb = VK_NULL_HANDLE;
    VkBuffer curIb = VK_NULL_HANDLE;
    ObjPC lastObjPC;
    int hasLastObjPC = 0;
    float lastBgPC[16] = {};
    int hasLastBgPC = 0;
    float glow = 1.0f;
    VkCommandPool cmdPool = VK_NULL_HANDLE;
    VkCommandBuffer cmds[MAX_FRAMES] = {};
    VkImage depthImage = VK_NULL_HANDLE;
    VkDeviceMemory depthMem = VK_NULL_HANDLE;
    VkImageView depthView = VK_NULL_HANDLE;
    Mesh cube;
    Mesh sphere;
    Mesh plane;
    Mesh disc;
    Mesh octa;
    Mesh torus;
    Mesh cylinder;
    Mesh cone;
    Mesh capsule;
    Mesh star;
    Mesh icosa;
    Mesh diamond;
};

static inline float vdot(const float a[3], const float b[3]) {
    return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
}

static void vnorm(float a[3]) {
    float l = std::sqrt(vdot(a, a));
    if (l > 1e-12f) {
        a[0] /= l;
        a[1] /= l;
        a[2] /= l;
    }
}

static void vcross(const float a[3], const float b[3], float o[3]) {
    o[0] = a[1] * b[2] - a[2] * b[1];
    o[1] = a[2] * b[0] - a[0] * b[2];
    o[2] = a[0] * b[1] - a[1] * b[0];
}

static void mat4_mul(float o[16], const float a[16], const float b[16]) {
    for (int col = 0; col < 4; col++) {
        for (int row = 0; row < 4; row++) {
            float s = 0.0f;
            for (int k = 0; k < 4; k++) {
                s += a[k * 4 + row] * b[col * 4 + k];
            }
            o[col * 4 + row] = s;
        }
    }
}

static void build_camera(CameraUBO* u, float aspect) {
    const float pi = 3.14159265358979f;
    float f = 1.0f / std::tan(44.0f * 0.5f * pi / 180.0f);
    float nearz = 0.1f;
    float farz = 150.0f;
    float proj[16];
    std::memset(proj, 0, sizeof(proj));
    proj[0] = f / aspect;
    proj[5] = -f;
    proj[10] = farz / (nearz - farz);
    proj[11] = -1.0f;
    proj[14] = farz * nearz / (nearz - farz);
    float eye[3] = {0.0f, 8.5f, 4.6f};
    float ctr[3] = {0.0f, 0.1f, -4.6f};
    float up[3] = {0.0f, 1.0f, 0.0f};
    float fw[3] = {ctr[0] - eye[0], ctr[1] - eye[1], ctr[2] - eye[2]};
    vnorm(fw);
    float s[3];
    vcross(fw, up, s);
    vnorm(s);
    float uu[3];
    vcross(s, fw, uu);
    float view[16];
    view[0] = s[0];
    view[1] = uu[0];
    view[2] = -fw[0];
    view[3] = 0.0f;
    view[4] = s[1];
    view[5] = uu[1];
    view[6] = -fw[1];
    view[7] = 0.0f;
    view[8] = s[2];
    view[9] = uu[2];
    view[10] = -fw[2];
    view[11] = 0.0f;
    view[12] = -vdot(s, eye);
    view[13] = -vdot(uu, eye);
    view[14] = vdot(fw, eye);
    view[15] = 1.0f;
    mat4_mul(u->viewProj, proj, view);
    u->eye[0] = eye[0];
    u->eye[1] = eye[1];
    u->eye[2] = eye[2];
    u->eye[3] = 1.0f;
}

static void quat_to_mat3(const float q[4], float out[9]) {
    float w = q[0];
    float x = q[1];
    float y = q[2];
    float z = q[3];
    out[0] = 1.0f - 2.0f * (y * y + z * z);
    out[1] = 2.0f * (x * y + w * z);
    out[2] = 2.0f * (x * z - w * y);
    out[3] = 2.0f * (x * y - w * z);
    out[4] = 1.0f - 2.0f * (x * x + z * z);
    out[5] = 2.0f * (y * z + w * x);
    out[6] = 2.0f * (x * z + w * y);
    out[7] = 2.0f * (y * z - w * x);
    out[8] = 1.0f - 2.0f * (x * x + y * y);
}

static uint32_t find_mem_type(Ctx* c, uint32_t bits, VkMemoryPropertyFlags props, int required) {
    VkPhysicalDeviceMemoryProperties mp;
    vkGetPhysicalDeviceMemoryProperties(c->phys, &mp);
    for (uint32_t i = 0; i < mp.memoryTypeCount; i++) {
        if ((bits & (1u << i)) && (mp.memoryTypes[i].propertyFlags & props) == props) {
            return i;
        }
    }
    if (!required) {
        for (uint32_t i = 0; i < mp.memoryTypeCount; i++) {
            if (bits & (1u << i)) return i;
        }
    }
    return 0xFFFFFFFFu;
}

static int create_buffer(Ctx* c, VkDeviceSize size, VkBufferUsageFlags usage, VkMemoryPropertyFlags props, int required, VkBuffer* buf, VkDeviceMemory* mem) {
    VkBufferCreateInfo bi;
    std::memset(&bi, 0, sizeof(bi));
    bi.sType = VK_STRUCTURE_TYPE_BUFFER_CREATE_INFO;
    bi.size = size;
    bi.usage = usage;
    bi.sharingMode = VK_SHARING_MODE_EXCLUSIVE;
    if (vkCreateBuffer(c->device, &bi, nullptr, buf) != VK_SUCCESS) return 0;
    VkMemoryRequirements req;
    vkGetBufferMemoryRequirements(c->device, *buf, &req);
    uint32_t type = find_mem_type(c, req.memoryTypeBits, props, required);
    if (type == 0xFFFFFFFFu) {
        vkDestroyBuffer(c->device, *buf, nullptr);
        *buf = VK_NULL_HANDLE;
        return 0;
    }
    VkMemoryAllocateInfo ai;
    std::memset(&ai, 0, sizeof(ai));
    ai.sType = VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO;
    ai.allocationSize = req.size;
    ai.memoryTypeIndex = type;
    if (vkAllocateMemory(c->device, &ai, nullptr, mem) != VK_SUCCESS) {
        vkDestroyBuffer(c->device, *buf, nullptr);
        *buf = VK_NULL_HANDLE;
        return 0;
    }
    vkBindBufferMemory(c->device, *buf, *mem, 0);
    return 1;
}

static int create_image(Ctx* c, uint32_t w, uint32_t h, VkFormat fmt, VkImageUsageFlags usage, VkImageAspectFlags aspect, VkImage* img, VkDeviceMemory* mem, VkImageView* view, VkSampleCountFlagBits samples = VK_SAMPLE_COUNT_1_BIT) {
    VkImageCreateInfo ii;
    std::memset(&ii, 0, sizeof(ii));
    ii.sType = VK_STRUCTURE_TYPE_IMAGE_CREATE_INFO;
    ii.imageType = VK_IMAGE_TYPE_2D;
    ii.format = fmt;
    ii.extent.width = w;
    ii.extent.height = h;
    ii.extent.depth = 1;
    ii.mipLevels = 1;
    ii.arrayLayers = 1;
    ii.samples = samples;
    ii.tiling = VK_IMAGE_TILING_OPTIMAL;
    ii.usage = usage;
    ii.sharingMode = VK_SHARING_MODE_EXCLUSIVE;
    ii.initialLayout = VK_IMAGE_LAYOUT_UNDEFINED;
    if (vkCreateImage(c->device, &ii, nullptr, img) != VK_SUCCESS) return 0;
    VkMemoryRequirements req;
    vkGetImageMemoryRequirements(c->device, *img, &req);
    uint32_t type = find_mem_type(c, req.memoryTypeBits, VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT, 0);
    if (type == 0xFFFFFFFFu) return 0;
    VkMemoryAllocateInfo ai;
    std::memset(&ai, 0, sizeof(ai));
    ai.sType = VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO;
    ai.allocationSize = req.size;
    ai.memoryTypeIndex = type;
    if (vkAllocateMemory(c->device, &ai, nullptr, mem) != VK_SUCCESS) return 0;
    if (vkBindImageMemory(c->device, *img, *mem, 0) != VK_SUCCESS) return 0;
    VkImageViewCreateInfo vi;
    std::memset(&vi, 0, sizeof(vi));
    vi.sType = VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO;
    vi.image = *img;
    vi.viewType = VK_IMAGE_VIEW_TYPE_2D;
    vi.format = fmt;
    vi.subresourceRange.aspectMask = aspect;
    vi.subresourceRange.levelCount = 1;
    vi.subresourceRange.layerCount = 1;
    if (vkCreateImageView(c->device, &vi, nullptr, view) != VK_SUCCESS) return 0;
    return 1;
}

static VkFormat choose_depth_format(VkPhysicalDevice pd) {
    const VkFormat cands[3] = {VK_FORMAT_D24_UNORM_S8_UINT, VK_FORMAT_D32_SFLOAT, VK_FORMAT_D16_UNORM};
    for (int i = 0; i < 3; i++) {
        VkFormatProperties fp;
        vkGetPhysicalDeviceFormatProperties(pd, cands[i], &fp);
        if (fp.optimalTilingFeatures & VK_FORMAT_FEATURE_DEPTH_STENCIL_ATTACHMENT_BIT) return cands[i];
    }
    return VK_FORMAT_D24_UNORM_S8_UINT;
}

static int create_instance(Ctx* c) {
    VkApplicationInfo app;
    std::memset(&app, 0, sizeof(app));
    app.sType = VK_STRUCTURE_TYPE_APPLICATION_INFO;
    app.pApplicationName = "RimeBreakout3D";
    app.applicationVersion = 1;
    app.pEngineName = "RimePhysics";
    app.engineVersion = 1;
    app.apiVersion = VK_API_VERSION_1_0;
    VkInstanceCreateInfo ci;
    std::memset(&ci, 0, sizeof(ci));
    ci.sType = VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO;
    ci.pApplicationInfo = &app;
#ifndef VK_OFFSCREEN_TEST
    const char* exts[2] = {VK_KHR_SURFACE_EXTENSION_NAME, VK_KHR_ANDROID_SURFACE_EXTENSION_NAME};
    ci.enabledExtensionCount = 2;
    ci.ppEnabledExtensionNames = exts;
#endif
    return vkCreateInstance(&ci, nullptr, &c->instance) == VK_SUCCESS;
}

#ifndef VK_OFFSCREEN_TEST
static int create_surface(Ctx* c) {
    VkAndroidSurfaceCreateInfoKHR sci;
    std::memset(&sci, 0, sizeof(sci));
    sci.sType = VK_STRUCTURE_TYPE_ANDROID_SURFACE_CREATE_INFO_KHR;
    sci.window = c->window;
    return vkCreateAndroidSurfaceKHR(c->instance, &sci, nullptr, &c->surface) == VK_SUCCESS;
}
#endif

static int pick_device(Ctx* c) {
    uint32_t n = 0;
    if (vkEnumeratePhysicalDevices(c->instance, &n, nullptr) != VK_SUCCESS || n == 0) return 0;
    std::vector<VkPhysicalDevice> devs(n);
    vkEnumeratePhysicalDevices(c->instance, &n, devs.data());
    for (uint32_t d = 0; d < n; d++) {
        VkPhysicalDevice pd = devs[d];
        uint32_t qn = 0;
        vkGetPhysicalDeviceQueueFamilyProperties(pd, &qn, nullptr);
        std::vector<VkQueueFamilyProperties> qs(qn);
        vkGetPhysicalDeviceQueueFamilyProperties(pd, &qn, qs.data());
        for (uint32_t i = 0; i < qn; i++) {
            if (!(qs[i].queueFlags & VK_QUEUE_GRAPHICS_BIT)) continue;
#ifndef VK_OFFSCREEN_TEST
            VkBool32 sup = VK_FALSE;
            vkGetPhysicalDeviceSurfaceSupportKHR(pd, i, c->surface, &sup);
            if (!sup) continue;
#endif
            c->phys = pd;
            c->queueFamily = i;
            return 1;
        }
    }
    return 0;
}

static void pick_samples(Ctx* c, int req) {
    int want = req >= 8 ? 8 : (req >= 4 ? 4 : (req >= 2 ? 2 : 1));
    VkPhysicalDeviceProperties props;
    vkGetPhysicalDeviceProperties(c->phys, &props);
    VkSampleCountFlags flags = props.limits.framebufferColorSampleCounts & props.limits.framebufferDepthSampleCounts;
    while (want > 1) {
        VkSampleCountFlagBits bit = want == 8 ? VK_SAMPLE_COUNT_8_BIT : (want == 4 ? VK_SAMPLE_COUNT_4_BIT : VK_SAMPLE_COUNT_2_BIT);
        if (flags & bit) {
            c->samples = bit;
            return;
        }
        want >>= 1;
    }
    c->samples = VK_SAMPLE_COUNT_1_BIT;
}

#ifndef VK_OFFSCREEN_TEST
static int choose_surface_format(Ctx* c) {
    uint32_t cnt = 0;
    if (vkGetPhysicalDeviceSurfaceFormatsKHR(c->phys, c->surface, &cnt, nullptr) != VK_SUCCESS || cnt == 0) return 0;
    std::vector<VkSurfaceFormatKHR> fmts(cnt);
    vkGetPhysicalDeviceSurfaceFormatsKHR(c->phys, c->surface, &cnt, fmts.data());
    const VkFormat prefer[3] = {VK_FORMAT_R8G8B8A8_UNORM, VK_FORMAT_B8G8R8A8_UNORM, VK_FORMAT_R8G8B8A8_SRGB};
    for (int p = 0; p < 3; p++) {
        for (uint32_t i = 0; i < cnt; i++) {
            if (fmts[i].format == prefer[p] && fmts[i].colorSpace == VK_COLOR_SPACE_SRGB_NONLINEAR_KHR) {
                c->colorFormat = fmts[i].format;
                c->colorSpace = fmts[i].colorSpace;
                return 1;
            }
        }
    }
    for (uint32_t i = 0; i < cnt; i++) {
        if (fmts[i].format != VK_FORMAT_UNDEFINED) {
            c->colorFormat = fmts[i].format;
            c->colorSpace = fmts[i].colorSpace;
            return 1;
        }
    }
    return 0;
}
#endif

static int create_device(Ctx* c) {
    float prio = 1.0f;
    VkDeviceQueueCreateInfo qi;
    std::memset(&qi, 0, sizeof(qi));
    qi.sType = VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO;
    qi.queueFamilyIndex = c->queueFamily;
    qi.queueCount = 1;
    qi.pQueuePriorities = &prio;
    VkDeviceCreateInfo di;
    std::memset(&di, 0, sizeof(di));
    di.sType = VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO;
    di.queueCreateInfoCount = 1;
    di.pQueueCreateInfos = &qi;
#ifndef VK_OFFSCREEN_TEST
    const char* exts[1] = {VK_KHR_SWAPCHAIN_EXTENSION_NAME};
    di.enabledExtensionCount = 1;
    di.ppEnabledExtensionNames = exts;
#endif
    if (vkCreateDevice(c->phys, &di, nullptr, &c->device) != VK_SUCCESS) return 0;
    vkGetDeviceQueue(c->device, c->queueFamily, 0, &c->queue);
    return 1;
}

static int create_render_pass(Ctx* c) {
    int msaa = c->samples != VK_SAMPLE_COUNT_1_BIT;
    VkAttachmentDescription att[3];
    std::memset(att, 0, sizeof(att));
#ifdef VK_OFFSCREEN_TEST
    VkImageLayout finalLayout = VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL;
#else
    VkImageLayout finalLayout = VK_IMAGE_LAYOUT_PRESENT_SRC_KHR;
#endif
    att[0].format = c->colorFormat;
    att[0].samples = c->samples;
    att[0].loadOp = VK_ATTACHMENT_LOAD_OP_CLEAR;
    att[0].storeOp = VK_ATTACHMENT_STORE_OP_STORE;
    att[0].stencilLoadOp = VK_ATTACHMENT_LOAD_OP_DONT_CARE;
    att[0].stencilStoreOp = VK_ATTACHMENT_STORE_OP_DONT_CARE;
    att[0].initialLayout = VK_IMAGE_LAYOUT_UNDEFINED;
    att[0].finalLayout = msaa ? VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL : finalLayout;
    att[1].format = c->depthFormat;
    att[1].samples = c->samples;
    att[1].loadOp = VK_ATTACHMENT_LOAD_OP_CLEAR;
    att[1].storeOp = VK_ATTACHMENT_STORE_OP_DONT_CARE;
    att[1].stencilLoadOp = VK_ATTACHMENT_LOAD_OP_DONT_CARE;
    att[1].stencilStoreOp = VK_ATTACHMENT_STORE_OP_DONT_CARE;
    att[1].initialLayout = VK_IMAGE_LAYOUT_UNDEFINED;
    att[1].finalLayout = VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL;
    att[2].format = c->colorFormat;
    att[2].samples = VK_SAMPLE_COUNT_1_BIT;
    att[2].loadOp = VK_ATTACHMENT_LOAD_OP_CLEAR;
    att[2].storeOp = VK_ATTACHMENT_STORE_OP_STORE;
    att[2].stencilLoadOp = VK_ATTACHMENT_LOAD_OP_DONT_CARE;
    att[2].stencilStoreOp = VK_ATTACHMENT_STORE_OP_DONT_CARE;
    att[2].initialLayout = VK_IMAGE_LAYOUT_UNDEFINED;
    att[2].finalLayout = finalLayout;
    VkAttachmentReference cref = {0, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL};
    VkAttachmentReference dref = {1, VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL};
    VkAttachmentReference rref = {2, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL};
    VkSubpassDescription sub;
    std::memset(&sub, 0, sizeof(sub));
    sub.pipelineBindPoint = VK_PIPELINE_BIND_POINT_GRAPHICS;
    sub.colorAttachmentCount = 1;
    sub.pColorAttachments = &cref;
    if (msaa) sub.pResolveAttachments = &rref;
    sub.pDepthStencilAttachment = &dref;
    VkSubpassDependency dep;
    std::memset(&dep, 0, sizeof(dep));
    dep.srcSubpass = VK_SUBPASS_EXTERNAL;
    dep.dstSubpass = 0;
    dep.srcStageMask = VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT | VK_PIPELINE_STAGE_EARLY_FRAGMENT_TESTS_BIT;
    dep.dstStageMask = VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT | VK_PIPELINE_STAGE_EARLY_FRAGMENT_TESTS_BIT;
    dep.srcAccessMask = 0;
    dep.dstAccessMask = VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT | VK_ACCESS_DEPTH_STENCIL_ATTACHMENT_WRITE_BIT;
    VkRenderPassCreateInfo rp;
    std::memset(&rp, 0, sizeof(rp));
    rp.sType = VK_STRUCTURE_TYPE_RENDER_PASS_CREATE_INFO;
    rp.attachmentCount = msaa ? 3 : 2;
    rp.pAttachments = att;
    rp.subpassCount = 1;
    rp.pSubpasses = &sub;
    rp.dependencyCount = 1;
    rp.pDependencies = &dep;
    return vkCreateRenderPass(c->device, &rp, nullptr, &c->renderPass) == VK_SUCCESS;
}

static int create_descriptors(Ctx* c) {
    VkDescriptorSetLayoutBinding b[1];
    std::memset(b, 0, sizeof(b));
    b[0].binding = 0;
    b[0].descriptorType = VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER;
    b[0].descriptorCount = 1;
    b[0].stageFlags = VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT;
    VkDescriptorSetLayoutCreateInfo li;
    std::memset(&li, 0, sizeof(li));
    li.sType = VK_STRUCTURE_TYPE_DESCRIPTOR_SET_LAYOUT_CREATE_INFO;
    li.bindingCount = 1;
    li.pBindings = b;
    if (vkCreateDescriptorSetLayout(c->device, &li, nullptr, &c->setLayout) != VK_SUCCESS) return 0;
    VkDescriptorPoolSize ps[1];
    ps[0].type = VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER;
    ps[0].descriptorCount = 1;
    VkDescriptorPoolCreateInfo pi;
    std::memset(&pi, 0, sizeof(pi));
    pi.sType = VK_STRUCTURE_TYPE_DESCRIPTOR_POOL_CREATE_INFO;
    pi.maxSets = 1;
    pi.poolSizeCount = 1;
    pi.pPoolSizes = ps;
    if (vkCreateDescriptorPool(c->device, &pi, nullptr, &c->descPool) != VK_SUCCESS) return 0;
    VkDescriptorSetAllocateInfo ai;
    std::memset(&ai, 0, sizeof(ai));
    ai.sType = VK_STRUCTURE_TYPE_DESCRIPTOR_SET_ALLOCATE_INFO;
    ai.descriptorPool = c->descPool;
    ai.descriptorSetCount = 1;
    ai.pSetLayouts = &c->setLayout;
    if (vkAllocateDescriptorSets(c->device, &ai, &c->descSet) != VK_SUCCESS) return 0;
    if (!create_buffer(c, sizeof(CameraUBO), VK_BUFFER_USAGE_UNIFORM_BUFFER_BIT, VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT, 1, &c->cameraBuf, &c->cameraMem)) return 0;
    if (vkMapMemory(c->device, c->cameraMem, 0, sizeof(CameraUBO), 0, &c->cameraMapped) != VK_SUCCESS) return 0;
    std::memset(c->cameraMapped, 0, sizeof(CameraUBO));
    {
        const VkDeviceSize instBytes = (VkDeviceSize)640 * 64u;
        if (!create_buffer(c, instBytes, VK_BUFFER_USAGE_VERTEX_BUFFER_BIT, VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT, 1, &c->instVb, &c->instMem)) return 0;
        if (vkMapMemory(c->device, c->instMem, 0, instBytes, 0, &c->instMapped) != VK_SUCCESS) return 0;
        std::memset(c->instMapped, 0, (size_t)instBytes);
    }
    VkDescriptorBufferInfo bi;
    bi.buffer = c->cameraBuf;
    bi.offset = 0;
    bi.range = sizeof(CameraUBO);
    VkWriteDescriptorSet w;
    std::memset(&w, 0, sizeof(w));
    w.sType = VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET;
    w.dstSet = c->descSet;
    w.dstBinding = 0;
    w.descriptorCount = 1;
    w.descriptorType = VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER;
    w.pBufferInfo = &bi;
    vkUpdateDescriptorSets(c->device, 1, &w, 0, nullptr);
    return 1;
}

static int create_layouts(Ctx* c) {
    VkPushConstantRange r1 = {VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT, 0, (uint32_t) sizeof(ObjPC)};
    VkPipelineLayoutCreateInfo li;
    std::memset(&li, 0, sizeof(li));
    li.sType = VK_STRUCTURE_TYPE_PIPELINE_LAYOUT_CREATE_INFO;
    li.setLayoutCount = 1;
    li.pSetLayouts = &c->setLayout;
    li.pushConstantRangeCount = 1;
    li.pPushConstantRanges = &r1;
    if (vkCreatePipelineLayout(c->device, &li, nullptr, &c->objLayout) != VK_SUCCESS) return 0;
    VkPushConstantRange r2 = {VK_SHADER_STAGE_FRAGMENT_BIT, 0, 64};
    li.setLayoutCount = 1;
    li.pSetLayouts = &c->setLayout;
    li.pPushConstantRanges = &r2;
    if (vkCreatePipelineLayout(c->device, &li, nullptr, &c->bgLayout) != VK_SUCCESS) return 0;
    return 1;
}

static VkPipeline make_pipe(Ctx* c, VkPipelineLayout layout, const unsigned int* vs, unsigned int vsBytes, const unsigned int* fs, unsigned int fsBytes, int depth_test, int depth_write, int blend, int vertex_input, int inst_input = 0) {
    VkShaderModuleCreateInfo vsci;
    std::memset(&vsci, 0, sizeof(vsci));
    vsci.sType = VK_STRUCTURE_TYPE_SHADER_MODULE_CREATE_INFO;
    vsci.codeSize = vsBytes;
    vsci.pCode = vs;
    VkShaderModule vmod = VK_NULL_HANDLE;
    if (vkCreateShaderModule(c->device, &vsci, nullptr, &vmod) != VK_SUCCESS) return VK_NULL_HANDLE;
    VkShaderModuleCreateInfo fsci;
    std::memset(&fsci, 0, sizeof(fsci));
    fsci.sType = VK_STRUCTURE_TYPE_SHADER_MODULE_CREATE_INFO;
    fsci.codeSize = fsBytes;
    fsci.pCode = fs;
    VkShaderModule fmod = VK_NULL_HANDLE;
    if (vkCreateShaderModule(c->device, &fsci, nullptr, &fmod) != VK_SUCCESS) {
        vkDestroyShaderModule(c->device, vmod, nullptr);
        return VK_NULL_HANDLE;
    }
    VkPipelineShaderStageCreateInfo stages[2];
    std::memset(stages, 0, sizeof(stages));
    stages[0].sType = VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO;
    stages[0].stage = VK_SHADER_STAGE_VERTEX_BIT;
    stages[0].module = vmod;
    stages[0].pName = "main";
    stages[1].sType = VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO;
    stages[1].stage = VK_SHADER_STAGE_FRAGMENT_BIT;
    stages[1].module = fmod;
    stages[1].pName = "main";
    VkVertexInputBindingDescription binds[2];
    std::memset(binds, 0, sizeof(binds));
    binds[0].binding = 0;
    binds[0].stride = 6 * sizeof(float);
    binds[0].inputRate = VK_VERTEX_INPUT_RATE_VERTEX;
    binds[1].binding = 1;
    binds[1].stride = 16 * sizeof(float);
    binds[1].inputRate = VK_VERTEX_INPUT_RATE_INSTANCE;
    VkVertexInputAttributeDescription attrs[6];
    std::memset(attrs, 0, sizeof(attrs));
    attrs[0].location = 0;
    attrs[0].binding = 0;
    attrs[0].format = VK_FORMAT_R32G32B32_SFLOAT;
    attrs[0].offset = 0;
    attrs[1].location = 1;
    attrs[1].binding = 0;
    attrs[1].format = VK_FORMAT_R32G32B32_SFLOAT;
    attrs[1].offset = 12;
    for (int i = 0; i < 4; i++) {
        attrs[2 + i].location = 2 + i;
        attrs[2 + i].binding = 1;
        attrs[2 + i].format = VK_FORMAT_R32G32B32A32_SFLOAT;
        attrs[2 + i].offset = (uint32_t)(i * 16);
    }
    VkPipelineVertexInputStateCreateInfo vi;
    std::memset(&vi, 0, sizeof(vi));
    vi.sType = VK_STRUCTURE_TYPE_PIPELINE_VERTEX_INPUT_STATE_CREATE_INFO;
    if (vertex_input) {
        vi.vertexBindingDescriptionCount = inst_input ? 2 : 1;
        vi.pVertexBindingDescriptions = binds;
        vi.vertexAttributeDescriptionCount = inst_input ? 6 : 2;
        vi.pVertexAttributeDescriptions = attrs;
    }
    VkPipelineInputAssemblyStateCreateInfo ia;
    std::memset(&ia, 0, sizeof(ia));
    ia.sType = VK_STRUCTURE_TYPE_PIPELINE_INPUT_ASSEMBLY_STATE_CREATE_INFO;
    ia.topology = VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST;
    VkPipelineViewportStateCreateInfo vp;
    std::memset(&vp, 0, sizeof(vp));
    vp.sType = VK_STRUCTURE_TYPE_PIPELINE_VIEWPORT_STATE_CREATE_INFO;
    vp.viewportCount = 1;
    vp.scissorCount = 1;
    VkPipelineRasterizationStateCreateInfo rs;
    std::memset(&rs, 0, sizeof(rs));
    rs.sType = VK_STRUCTURE_TYPE_PIPELINE_RASTERIZATION_STATE_CREATE_INFO;
    rs.polygonMode = VK_POLYGON_MODE_FILL;
    rs.cullMode = VK_CULL_MODE_NONE;
    rs.frontFace = VK_FRONT_FACE_COUNTER_CLOCKWISE;
    rs.lineWidth = 1.0f;
    VkPipelineMultisampleStateCreateInfo ms;
    std::memset(&ms, 0, sizeof(ms));
    ms.sType = VK_STRUCTURE_TYPE_PIPELINE_MULTISAMPLE_STATE_CREATE_INFO;
    ms.rasterizationSamples = c->samples;
    VkPipelineDepthStencilStateCreateInfo ds;
    std::memset(&ds, 0, sizeof(ds));
    ds.sType = VK_STRUCTURE_TYPE_PIPELINE_DEPTH_STENCIL_STATE_CREATE_INFO;
    ds.depthTestEnable = depth_test ? VK_TRUE : VK_FALSE;
    ds.depthWriteEnable = depth_write ? VK_TRUE : VK_FALSE;
    ds.depthCompareOp = VK_COMPARE_OP_LESS_OR_EQUAL;
    VkPipelineColorBlendAttachmentState cba;
    std::memset(&cba, 0, sizeof(cba));
    cba.blendEnable = blend ? VK_TRUE : VK_FALSE;
    cba.srcColorBlendFactor = VK_BLEND_FACTOR_SRC_ALPHA;
    cba.dstColorBlendFactor = VK_BLEND_FACTOR_ONE_MINUS_SRC_ALPHA;
    cba.colorBlendOp = VK_BLEND_OP_ADD;
    cba.srcAlphaBlendFactor = VK_BLEND_FACTOR_ONE;
    cba.dstAlphaBlendFactor = VK_BLEND_FACTOR_ONE_MINUS_SRC_ALPHA;
    cba.alphaBlendOp = VK_BLEND_OP_ADD;
    cba.colorWriteMask = VK_COLOR_COMPONENT_R_BIT | VK_COLOR_COMPONENT_G_BIT | VK_COLOR_COMPONENT_B_BIT | VK_COLOR_COMPONENT_A_BIT;
    VkPipelineColorBlendStateCreateInfo cb;
    std::memset(&cb, 0, sizeof(cb));
    cb.sType = VK_STRUCTURE_TYPE_PIPELINE_COLOR_BLEND_STATE_CREATE_INFO;
    cb.attachmentCount = 1;
    cb.pAttachments = &cba;
    VkDynamicState dyn[2] = {VK_DYNAMIC_STATE_VIEWPORT, VK_DYNAMIC_STATE_SCISSOR};
    VkPipelineDynamicStateCreateInfo dy;
    std::memset(&dy, 0, sizeof(dy));
    dy.sType = VK_STRUCTURE_TYPE_PIPELINE_DYNAMIC_STATE_CREATE_INFO;
    dy.dynamicStateCount = 2;
    dy.pDynamicStates = dyn;
    VkGraphicsPipelineCreateInfo gp;
    std::memset(&gp, 0, sizeof(gp));
    gp.sType = VK_STRUCTURE_TYPE_GRAPHICS_PIPELINE_CREATE_INFO;
    gp.stageCount = 2;
    gp.pStages = stages;
    gp.pVertexInputState = &vi;
    gp.pInputAssemblyState = &ia;
    gp.pViewportState = &vp;
    gp.pRasterizationState = &rs;
    gp.pMultisampleState = &ms;
    gp.pDepthStencilState = &ds;
    gp.pColorBlendState = &cb;
    gp.pDynamicState = &dy;
    gp.layout = layout;
    gp.renderPass = c->renderPass;
    gp.subpass = 0;
    VkPipeline pipe = VK_NULL_HANDLE;
    VkResult r = vkCreateGraphicsPipelines(c->device, VK_NULL_HANDLE, 1, &gp, nullptr, &pipe);
    vkDestroyShaderModule(c->device, vmod, nullptr);
    vkDestroyShaderModule(c->device, fmod, nullptr);
    return r == VK_SUCCESS ? pipe : VK_NULL_HANDLE;
}

static int create_pipelines(Ctx* c) {
    if (!create_layouts(c)) return 0;
    c->objPipe = make_pipe(c, c->objLayout, g_obj_vs, g_obj_vs_len, g_obj_fs, g_obj_fs_len, 1, 1, 0, 1);
    if (!c->objPipe) return 0;
    c->floorPipe = make_pipe(c, c->objLayout, g_obj_vs, g_obj_vs_len, g_floor_fs, g_floor_fs_len, 1, 1, 1, 1);
    if (!c->floorPipe) return 0;
    c->bgPipe = make_pipe(c, c->bgLayout, g_bg_vs, g_bg_vs_len, g_bg_fs, g_bg_fs_len, 0, 0, 0, 0);
    if (!c->bgPipe) return 0;
    c->surfPipe = make_pipe(c, c->objLayout, g_surf_vs, g_surf_vs_len, g_surf_fs, g_surf_fs_len, 1, 1, 1, 1);
    if (!c->surfPipe) return 0;
    c->instPipe = make_pipe(c, c->objLayout, g_inst_vs, g_inst_vs_len, g_inst_fs, g_inst_fs_len, 1, 1, 0, 1, 1);
    if (!c->instPipe) return 0;
    c->instBlendPipe = make_pipe(c, c->objLayout, g_inst_vs, g_inst_vs_len, g_inst_fs, g_inst_fs_len, 1, 0, 1, 1, 1);
    return c->instBlendPipe != VK_NULL_HANDLE;
}

static void push_vert(std::vector<float>& v, float px, float py, float pz, float nx, float ny, float nz) {
    v.push_back(px);
    v.push_back(py);
    v.push_back(pz);
    v.push_back(nx);
    v.push_back(ny);
    v.push_back(nz);
}

static void build_cube(std::vector<float>& v, std::vector<uint16_t>& idx) {
    const float nrm[6][3] = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    const float uax[6][3] = {{0, 1, 0}, {0, 1, 0}, {1, 0, 0}, {1, 0, 0}, {1, 0, 0}, {1, 0, 0}};
    const float vax[6][3] = {{0, 0, 1}, {0, 0, 1}, {0, 0, 1}, {0, 0, 1}, {0, 1, 0}, {0, 1, 0}};
    for (int f = 0; f < 6; f++) {
        uint16_t base = (uint16_t) (v.size() / 6);
        for (int k = 0; k < 4; k++) {
            float su = (k == 0 || k == 3) ? -0.5f : 0.5f;
            float sv = (k == 0 || k == 1) ? -0.5f : 0.5f;
            push_vert(v, nrm[f][0] * 0.5f + uax[f][0] * su + vax[f][0] * sv, nrm[f][1] * 0.5f + uax[f][1] * su + vax[f][1] * sv, nrm[f][2] * 0.5f + uax[f][2] * su + vax[f][2] * sv, nrm[f][0], nrm[f][1], nrm[f][2]);
        }
        idx.push_back(base);
        idx.push_back(base + 1);
        idx.push_back(base + 2);
        idx.push_back(base);
        idx.push_back(base + 2);
        idx.push_back(base + 3);
    }
}

static void build_sphere(std::vector<float>& v, std::vector<uint16_t>& idx, int lat, int lon) {
    int rows = lat + 1;
    int cols = lon + 1;
    for (int i = 0; i < rows; i++) {
        double phi = 3.14159265358979323846 * i / lat;
        float sp = (float) std::sin(phi);
        float cp = (float) std::cos(phi);
        for (int j = 0; j < cols; j++) {
            double th = 2.0 * 3.14159265358979323846 * j / lon;
            float nx = sp * (float) std::cos(th);
            float ny = cp;
            float nz = sp * (float) std::sin(th);
            push_vert(v, nx * 0.5f, ny * 0.5f, nz * 0.5f, nx, ny, nz);
        }
    }
    for (int i = 0; i < lat; i++) {
        for (int j = 0; j < lon; j++) {
            uint16_t a = (uint16_t) (i * cols + j);
            uint16_t b = (uint16_t) (a + cols);
            idx.push_back(a);
            idx.push_back(b);
            idx.push_back(a + 1);
            idx.push_back(a + 1);
            idx.push_back(b);
            idx.push_back(b + 1);
        }
    }
}

static void build_octahedron(std::vector<float>& v, std::vector<uint16_t>& idx) {
    const float p[6][3] = {
        {0.5f, 0.0f, 0.0f}, {-0.5f, 0.0f, 0.0f}, {0.0f, 0.5f, 0.0f},
        {0.0f, -0.5f, 0.0f}, {0.0f, 0.0f, 0.5f}, {0.0f, 0.0f, -0.5f}
    };
    const int faces[8][3] = {
        {0, 2, 4}, {2, 1, 4}, {1, 3, 4}, {3, 0, 4},
        {2, 0, 5}, {1, 2, 5}, {3, 1, 5}, {0, 3, 5}
    };
    for (int f = 0; f < 8; f++) {
        int ia = faces[f][0], ib = faces[f][1], ic = faces[f][2];
        float ax = p[ia][0], ay = p[ia][1], az = p[ia][2];
        float ux = p[ib][0] - ax, uy = p[ib][1] - ay, uz = p[ib][2] - az;
        float wx = p[ic][0] - ax, wy = p[ic][1] - ay, wz = p[ic][2] - az;
        float nx = uy * wz - uz * wy;
        float ny = uz * wx - ux * wz;
        float nz = ux * wy - uy * wx;
        float len = std::sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-6f) len = 1.0f;
        nx /= len; ny /= len; nz /= len;
        float cx = p[ia][0] + p[ib][0] + p[ic][0];
        float cy = p[ia][1] + p[ib][1] + p[ic][1];
        float cz = p[ia][2] + p[ib][2] + p[ic][2];
        if (nx * cx + ny * cy + nz * cz < 0.0f) {
            nx = -nx; ny = -ny; nz = -nz;
            int tmp = ib; ib = ic; ic = tmp;
        }
        uint16_t base = (uint16_t) (v.size() / 6);
        push_vert(v, p[ia][0], p[ia][1], p[ia][2], nx, ny, nz);
        push_vert(v, p[ib][0], p[ib][1], p[ib][2], nx, ny, nz);
        push_vert(v, p[ic][0], p[ic][1], p[ic][2], nx, ny, nz);
        idx.push_back(base);
        idx.push_back((uint16_t) (base + 1));
        idx.push_back((uint16_t) (base + 2));
    }
}

static void build_torus(std::vector<float>& v, std::vector<uint16_t>& idx, int majorSeg, int minorSeg) {
    const float majorR = 0.30f;
    const float minorR = 0.20f;
    int cols = minorSeg + 1;
    for (int i = 0; i < majorSeg; i++) {
        double u = 2.0 * 3.14159265358979323846 * i / majorSeg;
        float cu = (float) std::cos(u);
        float su = (float) std::sin(u);
        for (int j = 0; j < cols; j++) {
            double t = 2.0 * 3.14159265358979323846 * j / minorSeg;
            float ct = (float) std::cos(t);
            float st = (float) std::sin(t);
            float rr = majorR + minorR * ct;
            push_vert(v, rr * cu, minorR * st, rr * su, ct * cu, st, ct * su);
        }
    }
    for (int i = 0; i < majorSeg; i++) {
        int i2 = (i + 1) % majorSeg;
        for (int j = 0; j < minorSeg; j++) {
            uint16_t a = (uint16_t) (i * cols + j);
            uint16_t b = (uint16_t) (i2 * cols + j);
            idx.push_back(a);
            idx.push_back((uint16_t) (a + 1));
            idx.push_back(b);
            idx.push_back((uint16_t) (a + 1));
            idx.push_back((uint16_t) (b + 1));
            idx.push_back(b);
        }
    }
}

static void push_flat_tri(std::vector<float>& v, std::vector<uint16_t>& idx,
                          const float a[3], const float b[3], const float c[3]) {
    float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
    float wx = c[0] - a[0], wy = c[1] - a[1], wz = c[2] - a[2];
    float nx = uy * wz - uz * wy;
    float ny = uz * wx - ux * wz;
    float nz = ux * wy - uy * wx;
    float len = std::sqrt(nx * nx + ny * ny + nz * nz);
    if (len < 1e-9f) len = 1.0f;
    nx /= len; ny /= len; nz /= len;
    float cx = a[0] + b[0] + c[0];
    float cy = a[1] + b[1] + c[1];
    float cz = a[2] + b[2] + c[2];
    if (nx * cx + ny * cy + nz * cz < 0.0f) { nx = -nx; ny = -ny; nz = -nz; }
    uint16_t base = (uint16_t) (v.size() / 6);
    push_vert(v, a[0], a[1], a[2], nx, ny, nz);
    push_vert(v, b[0], b[1], b[2], nx, ny, nz);
    push_vert(v, c[0], c[1], c[2], nx, ny, nz);
    idx.push_back(base);
    idx.push_back((uint16_t) (base + 1));
    idx.push_back((uint16_t) (base + 2));
}

static void build_cylinder(std::vector<float>& v, std::vector<uint16_t>& idx, int seg) {
    const float r = 0.35f;
    const float h = 0.355f;
    uint16_t side = (uint16_t) (v.size() / 6);
    for (int j = 0; j <= seg; j++) {
        double a = 2.0 * 3.14159265358979323846 * j / seg;
        float ca = (float) std::cos(a);
        float sa = (float) std::sin(a);
        push_vert(v, ca * r, h, sa * r, ca, 0.0f, sa);
        push_vert(v, ca * r, -h, sa * r, ca, 0.0f, sa);
    }
    for (int j = 0; j < seg; j++) {
        uint16_t a = (uint16_t) (side + j * 2);
        uint16_t c = (uint16_t) (a + 2);
        idx.push_back(a);
        idx.push_back(c);
        idx.push_back((uint16_t) (c + 1));
        idx.push_back(a);
        idx.push_back((uint16_t) (c + 1));
        idx.push_back((uint16_t) (a + 1));
    }
    for (int cap = 0; cap < 2; cap++) {
        float y = cap == 0 ? h : -h;
        float ny = cap == 0 ? 1.0f : -1.0f;
        uint16_t center = (uint16_t) (v.size() / 6);
        push_vert(v, 0.0f, y, 0.0f, 0.0f, ny, 0.0f);
        uint16_t ring = (uint16_t) (v.size() / 6);
        for (int j = 0; j <= seg; j++) {
            double a = 2.0 * 3.14159265358979323846 * j / seg;
            push_vert(v, (float) std::cos(a) * r, y, (float) std::sin(a) * r, 0.0f, ny, 0.0f);
        }
        for (int j = 0; j < seg; j++) {
            idx.push_back(center);
            if (cap == 0) {
                idx.push_back((uint16_t) (ring + j + 1));
                idx.push_back((uint16_t) (ring + j));
            } else {
                idx.push_back((uint16_t) (ring + j));
                idx.push_back((uint16_t) (ring + j + 1));
            }
        }
    }
}

static void build_cone(std::vector<float>& v, std::vector<uint16_t>& idx, int seg) {
    const float R = 0.40f;
    const float topY = 0.5f;
    const float botY = -0.30f;
    const float H = topY - botY;
    const float nl = std::sqrt(H * H + R * R);
    uint16_t apex = (uint16_t) (v.size() / 6);
    push_vert(v, 0.0f, topY, 0.0f, R / nl, H / nl, 0.0f);
    uint16_t side = (uint16_t) (v.size() / 6);
    for (int j = 0; j <= seg; j++) {
        double a = 2.0 * 3.14159265358979323846 * j / seg;
        float ca = (float) std::cos(a);
        float sa = (float) std::sin(a);
        push_vert(v, ca * R, botY, sa * R, ca * H / nl, R / nl, sa * H / nl);
    }
    for (int j = 0; j < seg; j++) {
        idx.push_back(apex);
        idx.push_back((uint16_t) (side + j + 1));
        idx.push_back((uint16_t) (side + j));
    }
    uint16_t center = (uint16_t) (v.size() / 6);
    push_vert(v, 0.0f, botY, 0.0f, 0.0f, -1.0f, 0.0f);
    uint16_t ring = (uint16_t) (v.size() / 6);
    for (int j = 0; j <= seg; j++) {
        double a = 2.0 * 3.14159265358979323846 * j / seg;
        push_vert(v, (float) std::cos(a) * R, botY, (float) std::sin(a) * R, 0.0f, -1.0f, 0.0f);
    }
    for (int j = 0; j < seg; j++) {
        idx.push_back(center);
        idx.push_back((uint16_t) (ring + j));
        idx.push_back((uint16_t) (ring + j + 1));
    }
}

static void build_capsule(std::vector<float>& v, std::vector<uint16_t>& idx, int seg, int capLat) {
    const float r = 0.32f;
    const float h = 0.18f;
    int cols = seg + 1;
    uint16_t top = (uint16_t) (v.size() / 6);
    for (int i = 0; i <= capLat; i++) {
        double phi = 3.14159265358979323846 * 0.5 * i / capLat;
        float sp = (float) std::sin(phi);
        float cp = (float) std::cos(phi);
        for (int j = 0; j <= seg; j++) {
            double a = 2.0 * 3.14159265358979323846 * j / seg;
            float nx = cp * (float) std::cos(a);
            float ny = sp;
            float nz = cp * (float) std::sin(a);
            push_vert(v, nx * r, h + ny * r, nz * r, nx, ny, nz);
        }
    }
    uint16_t lower = (uint16_t) (v.size() / 6);
    for (int i = 0; i <= capLat; i++) {
        double phi = 3.14159265358979323846 * 0.5 * i / capLat;
        float sp = (float) std::sin(phi);
        float cp = (float) std::cos(phi);
        for (int j = 0; j <= seg; j++) {
            double a = 2.0 * 3.14159265358979323846 * j / seg;
            float nx = cp * (float) std::cos(a);
            float ny = -sp;
            float nz = cp * (float) std::sin(a);
            push_vert(v, nx * r, -h + ny * r, nz * r, nx, ny, nz);
        }
    }
    for (int j = 0; j < seg; j++) {
        uint16_t ua = (uint16_t) (top + j); // 上半球第 0 行为赤道（phi=0）
        uint16_t ub = (uint16_t) (ua + 1);
        uint16_t la = (uint16_t) (lower + j);
        uint16_t lb = (uint16_t) (la + 1);
        idx.push_back(ua);
        idx.push_back(la);
        idx.push_back(lb);
        idx.push_back(ua);
        idx.push_back(lb);
        idx.push_back(ub);
        for (int i = 0; i < capLat; i++) {
            uint16_t a = (uint16_t) (top + i * cols + j);
            uint16_t d = (uint16_t) (a + cols);
            idx.push_back(a);
            idx.push_back(d);
            idx.push_back((uint16_t) (d + 1));
            idx.push_back(a);
            idx.push_back((uint16_t) (d + 1));
            idx.push_back((uint16_t) (a + 1));
        }
        for (int i = 0; i < capLat; i++) {
            uint16_t a = (uint16_t) (lower + i * cols + j);
            uint16_t d = (uint16_t) (a + cols);
            idx.push_back((uint16_t) (a + 1));
            idx.push_back((uint16_t) (d + 1));
            idx.push_back(d);
            idx.push_back((uint16_t) (a + 1));
            idx.push_back(d);
            idx.push_back(a);
        }
    }
}

static void build_star(std::vector<float>& v, std::vector<uint16_t>& idx) {
    const float ov[6][3] = {
        {0.30f, 0.0f, 0.0f}, {-0.30f, 0.0f, 0.0f}, {0.0f, 0.30f, 0.0f},
        {0.0f, -0.30f, 0.0f}, {0.0f, 0.0f, 0.30f}, {0.0f, 0.0f, -0.30f}
    };
    const int faces[8][3] = {
        {0, 2, 4}, {2, 1, 4}, {1, 3, 4}, {3, 0, 4},
        {2, 0, 5}, {1, 2, 5}, {3, 1, 5}, {0, 3, 5}
    };
    for (int f = 0; f < 8; f++) {
        const float* a = ov[faces[f][0]];
        const float* b = ov[faces[f][1]];
        const float* c = ov[faces[f][2]];
        float cx = a[0] + b[0] + c[0];
        float cy = a[1] + b[1] + c[1];
        float cz = a[2] + b[2] + c[2];
        float len = std::sqrt(cx * cx + cy * cy + cz * cz);
        float apex[3] = {cx / len * 0.5f, cy / len * 0.5f, cz / len * 0.5f};
        push_flat_tri(v, idx, a, b, apex);
        push_flat_tri(v, idx, b, c, apex);
        push_flat_tri(v, idx, c, a, apex);
    }
}

static void build_icosahedron(std::vector<float>& v, std::vector<uint16_t>& idx) {
    const float phi = (1.0f + std::sqrt(5.0f)) / 2.0f;
    const float s = 0.5f / std::sqrt(1.0f + phi * phi);
    const float verts[12][3] = {
        {-s, phi * s, 0.0f}, {s, phi * s, 0.0f}, {-s, -phi * s, 0.0f}, {s, -phi * s, 0.0f},
        {0.0f, -s, phi * s}, {0.0f, s, phi * s}, {0.0f, -s, -phi * s}, {0.0f, s, -phi * s},
        {phi * s, 0.0f, -s}, {phi * s, 0.0f, s}, {-phi * s, 0.0f, -s}, {-phi * s, 0.0f, s}
    };
    const int faces[20][3] = {
        {0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11},
        {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8},
        {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9},
        {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}
    };
    for (int f = 0; f < 20; f++) {
        push_flat_tri(v, idx, verts[faces[f][0]], verts[faces[f][1]], verts[faces[f][2]]);
    }
}

static void build_diamond(std::vector<float>& v, std::vector<uint16_t>& idx, int seg) {
    const float r = 0.38f;
    const float top[3] = {0.0f, 0.5f, 0.0f};
    const float bot[3] = {0.0f, -0.5f, 0.0f};
    for (int j = 0; j < seg; j++) {
        double a0 = 2.0 * 3.14159265358979323846 * j / seg;
        double a1 = 2.0 * 3.14159265358979323846 * (j + 1) / seg;
        float p0[3] = {(float) std::cos(a0) * r, 0.0f, (float) std::sin(a0) * r};
        float p1[3] = {(float) std::cos(a1) * r, 0.0f, (float) std::sin(a1) * r};
        push_flat_tri(v, idx, top, p0, p1);
        push_flat_tri(v, idx, bot, p1, p0);
    }
}

static void build_plane(std::vector<float>& v, std::vector<uint16_t>& idx) {
    push_vert(v, -0.5f, 0, -0.5f, 0, 1, 0);
    push_vert(v, 0.5f, 0, -0.5f, 0, 1, 0);
    push_vert(v, 0.5f, 0, 0.5f, 0, 1, 0);
    push_vert(v, -0.5f, 0, 0.5f, 0, 1, 0);
    idx.push_back(0);
    idx.push_back(2);
    idx.push_back(1);
    idx.push_back(0);
    idx.push_back(3);
    idx.push_back(2);
}

static void build_disc(std::vector<float>& v, std::vector<uint16_t>& idx, int seg) {
    push_vert(v, 0, 0, 0, 0, 1, 0);
    for (int i = 0; i <= seg; i++) {
        double a = 2.0 * 3.14159265358979323846 * i / seg;
        push_vert(v, (float) std::cos(a) * 0.5f, 0, (float) std::sin(a) * 0.5f, 0, 1, 0);
    }
    for (int i = 0; i < seg; i++) {
        idx.push_back(0);
        idx.push_back((uint16_t) (i + 2));
        idx.push_back((uint16_t) (i + 1));
    }
}

static int upload_mesh(Ctx* c, Mesh* m, const std::vector<float>& v, const std::vector<uint16_t>& idx) {
    if (v.empty() || idx.empty()) return 0;
    if (!create_buffer(c, v.size() * sizeof(float), VK_BUFFER_USAGE_VERTEX_BUFFER_BIT, VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT, 1, &m->vb, &m->vbMem)) return 0;
    void* p = nullptr;
    vkMapMemory(c->device, m->vbMem, 0, v.size() * sizeof(float), 0, &p);
    std::memcpy(p, v.data(), v.size() * sizeof(float));
    vkUnmapMemory(c->device, m->vbMem);
    if (!create_buffer(c, idx.size() * sizeof(uint16_t), VK_BUFFER_USAGE_INDEX_BUFFER_BIT, VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT, 1, &m->ib, &m->ibMem)) return 0;
    p = nullptr;
    vkMapMemory(c->device, m->ibMem, 0, idx.size() * sizeof(uint16_t), 0, &p);
    std::memcpy(p, idx.data(), idx.size() * sizeof(uint16_t));
    vkUnmapMemory(c->device, m->ibMem);
    m->count = (uint32_t) idx.size();
    return 1;
}

static int create_meshes(Ctx* c) {
    std::vector<float> v;
    std::vector<uint16_t> idx;
    build_cube(v, idx);
    if (!upload_mesh(c, &c->cube, v, idx)) return 0;
    v.clear();
    idx.clear();
    build_sphere(v, idx, 18, 28);
    if (!upload_mesh(c, &c->sphere, v, idx)) return 0;
    v.clear();
    idx.clear();
    build_plane(v, idx);
    if (!upload_mesh(c, &c->plane, v, idx)) return 0;
    v.clear();
    idx.clear();
    build_disc(v, idx, 28);
    if (!upload_mesh(c, &c->disc, v, idx)) return 0;
    v.clear();
    idx.clear();
    build_octahedron(v, idx);
    if (!upload_mesh(c, &c->octa, v, idx)) return 0;
    v.clear();
    idx.clear();
    build_torus(v, idx, 36, 18);
    if (!upload_mesh(c, &c->torus, v, idx)) return 0;
    v.clear();
    idx.clear();
    build_cylinder(v, idx, 28);
    if (!upload_mesh(c, &c->cylinder, v, idx)) return 0;
    v.clear();
    idx.clear();
    build_cone(v, idx, 28);
    if (!upload_mesh(c, &c->cone, v, idx)) return 0;
    v.clear();
    idx.clear();
    build_capsule(v, idx, 28, 8);
    if (!upload_mesh(c, &c->capsule, v, idx)) return 0;
    v.clear();
    idx.clear();
    build_star(v, idx);
    if (!upload_mesh(c, &c->star, v, idx)) return 0;
    v.clear();
    idx.clear();
    build_icosahedron(v, idx);
    if (!upload_mesh(c, &c->icosa, v, idx)) return 0;
    v.clear();
    idx.clear();
    build_diamond(v, idx, 8);
    return upload_mesh(c, &c->diamond, v, idx);
}

static void put_inst(float* base, uint32_t* cur, float x, float y, float z, float sx, float sy, float sz,
                     float r, float g, float b, float emissive, float spec, float rim, float alpha, float pattern, float mode) {
    uint32_t o = (*cur) * 16u;
    float* p = base + o;
    p[0] = x; p[1] = y; p[2] = z; p[3] = pattern;
    p[4] = sx; p[5] = sy; p[6] = sz; p[7] = alpha;
    p[8] = r; p[9] = g; p[10] = b; p[11] = emissive;
    p[12] = spec; p[13] = rim; p[14] = mode; p[15] = 0.0f;
    (*cur)++;
}

static void draw_instances(Ctx* c, VkCommandBuffer cmd, VkPipeline pipe, const Mesh* m, uint32_t firstInst, uint32_t count) {
    if (count == 0) return;
    if (c->curPipe != pipe) {
        vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipe);
        c->curPipe = pipe;
        c->hasLastObjPC = 0;
    }
    if (c->curVb != m->vb) {
        VkDeviceSize voff = 0;
        vkCmdBindVertexBuffers(cmd, 0, 1, &m->vb, &voff);
        c->curVb = m->vb;
    }
    VkDeviceSize ioff = (VkDeviceSize)firstInst * 64u;
    vkCmdBindVertexBuffers(cmd, 1, 1, &c->instVb, &ioff);
    if (c->curIb != m->ib) {
        vkCmdBindIndexBuffer(cmd, m->ib, 0, VK_INDEX_TYPE_UINT16);
        c->curIb = m->ib;
    }
    vkCmdDrawIndexed(cmd, m->count, count, 0, 0, 0);
}

static void push_obj(Ctx* c, VkCommandBuffer cmd, VkPipelineLayout layout, float px, float py, float pz, const float* rot9, float sx, float sy, float sz, float r, float g, float b, float emissive, float spec, float rim, float alpha, float pattern) {
    ObjPC pc;
    std::memset(&pc, 0, sizeof(pc));
    pc.pos[0] = px;
    pc.pos[1] = py;
    pc.pos[2] = pz;
    if (rot9) {
        for (int col = 0; col < 3; col++) {
            for (int row = 0; row < 3; row++) {
                pc.rot[col * 4 + row] = rot9[col * 3 + row];
            }
            pc.rot[col * 4 + 3] = 0.0f;
        }
    } else {
        pc.rot[0] = 1.0f;
        pc.rot[5] = 1.0f;
        pc.rot[10] = 1.0f;
    }
    pc.rot[15] = 1.0f;
    pc.scale[0] = sx;
    pc.scale[1] = sy;
    pc.scale[2] = sz;
    pc.scale[3] = pattern;
    pc.color[0] = r;
    pc.color[1] = g;
    pc.color[2] = b;
    pc.color[3] = emissive;
    pc.params[0] = spec;
    pc.params[1] = rim;
    pc.params[2] = alpha;
    pc.params[3] = 0.0f;
    if (!c->hasLastObjPC || std::memcmp(&c->lastObjPC, &pc, sizeof(pc)) != 0) {
        vkCmdPushConstants(cmd, layout, VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT, 0, sizeof(pc), &pc);
        std::memcpy(&c->lastObjPC, &pc, sizeof(pc));
        c->hasLastObjPC = 1;
    }
}

static void push_surface(Ctx* c, VkCommandBuffer cmd, VkPipelineLayout pcLayout, const float* s, float glow) {
    ObjPC pc;
    std::memset(&pc, 0, sizeof(pc));
    pc.pos[0] = s[0];
    pc.pos[1] = s[1];
    pc.pos[2] = s[2];
    pc.pos[3] = s[3];
    pc.rot[0] = 1.0f;
    pc.rot[5] = 1.0f;
    pc.rot[10] = 1.0f;
    pc.rot[15] = 1.0f;
    pc.scale[0] = s[4];
    pc.scale[1] = s[5];
    pc.scale[2] = s[6];
    pc.scale[3] = s[3];
    pc.color[0] = s[7];
    pc.color[1] = s[8];
    pc.color[2] = s[9];
    pc.color[3] = s[10] * (glow > 0.15f ? glow : 0.15f);
    pc.params[0] = s[11];
    pc.params[1] = s[12];
    pc.params[2] = s[13];
    pc.params[3] = s[14];
    if (!c->hasLastObjPC || std::memcmp(&c->lastObjPC, &pc, sizeof(pc)) != 0) {
        vkCmdPushConstants(cmd, pcLayout, VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT, 0, sizeof(pc), &pc);
        std::memcpy(&c->lastObjPC, &pc, sizeof(pc));
        c->hasLastObjPC = 1;
    }
}

static void draw_mesh(Ctx* c, VkCommandBuffer cmd, const Mesh* m, float px, float py, float pz, const float* rot9, float sx, float sy, float sz, float r, float g, float b, float emissive, float spec, float rim, float alpha, float pattern) {
    if (c->curPipe != c->objPipe) {
        vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, c->objPipe);
        c->curPipe = c->objPipe;
    }
    if (c->curVb != m->vb) {
        VkDeviceSize off = 0;
        vkCmdBindVertexBuffers(cmd, 0, 1, &m->vb, &off);
        c->curVb = m->vb;
    }
    if (c->curIb != m->ib) {
        vkCmdBindIndexBuffer(cmd, m->ib, 0, VK_INDEX_TYPE_UINT16);
        c->curIb = m->ib;
    }
    push_obj(c, cmd, c->objLayout, px, py, pz, rot9, sx, sy, sz, r, g, b, emissive, spec, rim, alpha, pattern);
    vkCmdDrawIndexed(cmd, m->count, 1, 0, 0, 0);
}

static void draw_box(Ctx* c, VkCommandBuffer cmd, float cx, float cy, float cz, float sx, float sy, float sz, float r, float g, float b, float emissive, float spec, float rim) {
    draw_mesh(c, cmd, &c->cube, cx, cy, cz, nullptr, sx, sy, sz, r, g, b, emissive, spec, rim, 1.0f, 0.0f);
}

static void record_scene(Ctx* c, VkCommandBuffer cmd, const float* scene, uint32_t w, uint32_t h, VkFramebuffer fb, const float* lines = nullptr, int lineCount = 0) {
    c->curPipe = VK_NULL_HANDLE;
    c->curVb = VK_NULL_HANDLE;
    c->curIb = VK_NULL_HANDLE;
    c->hasLastObjPC = 0;
    c->hasLastBgPC = 0;
    VkClearValue clears[3];
    clears[0].color.float32[0] = 0.008f;
    clears[0].color.float32[1] = 0.018f;
    clears[0].color.float32[2] = 0.05f;
    clears[0].color.float32[3] = 1.0f;
    clears[1].depthStencil.depth = 1.0f;
    clears[1].depthStencil.stencil = 0;
    clears[2] = clears[0];
    VkRenderPassBeginInfo rbi;
    std::memset(&rbi, 0, sizeof(rbi));
    rbi.sType = VK_STRUCTURE_TYPE_RENDER_PASS_BEGIN_INFO;
    rbi.renderPass = c->renderPass;
    rbi.framebuffer = fb;
    rbi.renderArea.offset.x = 0;
    rbi.renderArea.offset.y = 0;
    rbi.renderArea.extent.width = w;
    rbi.renderArea.extent.height = h;
    rbi.clearValueCount = c->samples != VK_SAMPLE_COUNT_1_BIT ? 3 : 2;
    rbi.pClearValues = clears;
    vkCmdBeginRenderPass(cmd, &rbi, VK_SUBPASS_CONTENTS_INLINE);

    VkViewport vp;
    vp.x = 0.0f;
    vp.y = 0.0f;
    vp.width = (float) w;
    vp.height = (float) h;
    vp.minDepth = 0.0f;
    vp.maxDepth = 1.0f;
    VkRect2D sc;
    sc.offset.x = 0;
    sc.offset.y = 0;
    sc.extent.width = w;
    sc.extent.height = h;
    vkCmdSetViewport(cmd, 0, 1, &vp);
    vkCmdSetScissor(cmd, 0, 1, &sc);

    vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, c->bgPipe);
    c->curPipe = c->bgPipe;
    vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, c->bgLayout, 0, 1, &c->descSet, 0, nullptr);
    const float* tail = &scene[SCENE_TAIL];
    float bgpc[16];
    std::memset(bgpc, 0, sizeof(bgpc));
    bgpc[0] = (float) w / (float) h;
    bgpc[1] = tail[0];
    bgpc[2] = tail[9];
    bgpc[4] = tail[3];
    bgpc[5] = tail[4];
    bgpc[6] = tail[5];
    bgpc[8] = tail[6];
    bgpc[9] = tail[7];
    bgpc[10] = tail[8];
    bgpc[12] = tail[12];
    bgpc[13] = tail[13];
    bgpc[14] = tail[14];
    vkCmdPushConstants(cmd, c->bgLayout, VK_SHADER_STAGE_FRAGMENT_BIT, 0, 64, bgpc);
    std::memcpy(c->lastBgPC, bgpc, 64);
    c->hasLastBgPC = 1;
    vkCmdDraw(cmd, 3, 1, 0, 0);
    // 背景使用不同 pipeline layout，切回物体 layout 时 push constants 失效
    c->hasLastObjPC = 0;

    vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, c->objLayout, 0, 1, &c->descSet, 0, nullptr);

    vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, c->floorPipe);
    c->curPipe = c->floorPipe;
    c->hasLastObjPC = 0;
    VkDeviceSize off = 0;
    vkCmdBindVertexBuffers(cmd, 0, 1, &c->plane.vb, &off);
    vkCmdBindIndexBuffer(cmd, c->plane.ib, 0, VK_INDEX_TYPE_UINT16);
    c->curVb = c->plane.vb;
    c->curIb = c->plane.ib;
    push_obj(c, cmd, c->objLayout, 0.0f, 0.0f, -4.8f, nullptr, 10.8f, 1.0f, 13.2f, 1.0f, 1.0f, 1.0f, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f);
    vkCmdDrawIndexed(cmd, c->plane.count, 1, 0, 0, 0);

    // ---- 实例化批量绘制：数百个盒子 / 球 / 圆盘实例合并为少量 draw call ----
    float* ibase = (float*)c->instMapped;
    uint32_t cur = 0;
    const float glowScale = tail[0] > 0.15f ? tail[0] : 0.15f;

    // 1) 不透明立方体：装饰墙/描边 + 砖块 + 粒子 + 盒形不透明表面
    uint32_t gStart = cur;
    put_inst(ibase, &cur, -4.25f, 1.6f, -4.9f, 0.5f, 3.2f, 14.0f, 0.085f, 0.13f, 0.26f, 0.04f, 0.5f, 0.35f, 1.0f, 0.0f, 0.0f);
    put_inst(ibase, &cur, 4.25f, 1.6f, -4.9f, 0.5f, 3.2f, 14.0f, 0.085f, 0.13f, 0.26f, 0.04f, 0.5f, 0.35f, 1.0f, 0.0f, 0.0f);
    put_inst(ibase, &cur, 0.0f, 1.8f, -11.15f, 9.0f, 3.6f, 0.5f, 0.085f, 0.13f, 0.26f, 0.04f, 0.5f, 0.35f, 1.0f, 0.0f, 0.0f);
    put_inst(ibase, &cur, -4.04f, 0.06f, -4.9f, 0.1f, 0.1f, 14.0f, 0.08f, 0.85f, 1.0f, 1.25f, 0.1f, 0.0f, 1.0f, 0.0f, 0.0f);
    put_inst(ibase, &cur, 4.04f, 0.06f, -4.9f, 0.1f, 0.1f, 14.0f, 0.08f, 0.85f, 1.0f, 1.25f, 0.1f, 0.0f, 1.0f, 0.0f, 0.0f);
    put_inst(ibase, &cur, 0.0f, 1.55f, -10.88f, 8.0f, 0.06f, 0.04f, 0.85f, 0.28f, 1.0f, 1.3f, 0.1f, 0.0f, 1.0f, 0.0f, 0.0f);

    int brickCount = (int) scene[8];
    if (brickCount > MAX_BRICKS) brickCount = MAX_BRICKS;
    for (int i = 0; i < brickCount; i++) {
        const float* b = &scene[SCENE_BRICK_OFF + i * BRICK_STRIDE];
        int hp = (int) b[3];
        float v = 0.72f + 0.14f * (float) (hp - 1);
        float em = 0.24f + 0.16f * (float) (hp - 1);
        put_inst(ibase, &cur, b[0], b[1], b[2], 0.76f, 0.84f, 0.56f, b[4] * v, b[5] * v, b[6] * v, em, 0.38f, 0.55f, 1.0f, 0.0f, 0.0f);
    }
    float pr = scene[10], pg = scene[11], pb = scene[12];
    if (pr + pg + pb < 0.02f) { pr = 0.30f; pg = 0.90f; pb = 1.0f; }
    float paddleHalfX = tail[16];
    if (!(paddleHalfX > 0.05f)) paddleHalfX = 0.95f;
    if (paddleHalfX < 0.55f) paddleHalfX = 0.55f;
    if (paddleHalfX > 1.55f) paddleHalfX = 1.55f;
    put_inst(ibase, &cur, scene[7], 0.26f, -0.9f, paddleHalfX * 2.0f, 0.52f, 0.4f, pr, pg, pb, 0.38f, 0.55f, 0.9f, 1.0f, 0.0f, 0.0f);
    int particleCount = (int) scene[9];
    if (particleCount > MAX_PARTICLES) particleCount = MAX_PARTICLES;
    for (int i = 0; i < particleCount; i++) {
        const float* p = &scene[SCENE_PARTICLE_OFF + i * 8];
        float szp = p[3];
        put_inst(ibase, &cur, p[0], p[1], p[2], szp, szp, szp, p[4], p[5], p[6], 1.0f, 0.25f, 0.0f, 1.0f, 0.0f, 0.0f);
    }
    int surfCount = (int) scene[SCENE_SURF_COUNT];
    if (surfCount > MAX_SURFACES) surfCount = MAX_SURFACES;
    for (int i = 0; i < surfCount; i++) {
        const float* s = &scene[SCENE_SURF_OFF + i * SURF_STRIDE];
        if ((int) s[3] == SURF_BOX && s[13] >= 0.999f) {
            put_inst(ibase, &cur, s[0], s[1], s[2], s[4], s[5], s[6], s[7], s[8], s[9], s[10] * glowScale, s[11], s[12], 1.0f, s[14], 1.0f);
        }
    }
    draw_instances(c, cmd, c->instPipe, &c->cube, gStart, cur - gStart);

    // 2) 不透明球体表面（shape=1）
    gStart = cur;
    for (int i = 0; i < surfCount; i++) {
        const float* s = &scene[SCENE_SURF_OFF + i * SURF_STRIDE];
        if ((int) s[3] == SURF_SPHERE && s[13] >= 0.999f) {
            put_inst(ibase, &cur, s[0], s[1], s[2], s[4], s[5], s[6], s[7], s[8], s[9], s[10] * glowScale, s[11], s[12], 1.0f, s[14], 1.0f);
        }
    }
    draw_instances(c, cmd, c->instPipe, &c->sphere, gStart, cur - gStart);

    // 3) 不透明平面与圆盘表面
    gStart = cur;
    for (int i = 0; i < surfCount; i++) {
        const float* s = &scene[SCENE_SURF_OFF + i * SURF_STRIDE];
        if ((int) s[3] == SURF_PLANE && s[13] >= 0.999f) {
            put_inst(ibase, &cur, s[0], s[1], s[2], s[4], s[5], s[6], s[7], s[8], s[9], s[10] * glowScale, s[11], s[12], 1.0f, s[14], 1.0f);
        }
    }
    draw_instances(c, cmd, c->instPipe, &c->plane, gStart, cur - gStart);
    gStart = cur;
    for (int i = 0; i < surfCount; i++) {
        const float* s = &scene[SCENE_SURF_OFF + i * SURF_STRIDE];
        if ((int) s[3] == SURF_DISC && s[13] >= 0.999f) {
            put_inst(ibase, &cur, s[0], s[1], s[2], s[4], s[5], s[6], s[7], s[8], s[9], s[10] * glowScale, s[11], s[12], 1.0f, s[14], 1.0f);
        }
    }
    draw_instances(c, cmd, c->instPipe, &c->disc, gStart, cur - gStart);

    // 4) 球本体（保留四元数旋转的精确变换；半径/形状/颜色来自场景尾部设置槽）
    float bx = scene[0];
    float by = scene[1];
    float bz = scene[2];
    float ballR = tail[1];
    if (!(ballR >= 0.16f && ballR <= 0.42f)) ballR = 0.26f;
    int ballShape = (int) tail[2];
    float bcr = tail[10], bcg = tail[11], bcb = tail[15];
    if (bcr + bcg + bcb < 0.02f) { bcr = 0.86f; bcg = 0.95f; bcb = 1.0f; }
    const Mesh* ballMesh = ballShape == 1 ? &c->cube
        : ballShape == 2 ? &c->octa
        : ballShape == 3 ? &c->torus
        : ballShape == 4 ? &c->cylinder
        : ballShape == 5 ? &c->cone
        : ballShape == 6 ? &c->capsule
        : ballShape == 7 ? &c->star
        : ballShape == 8 ? &c->icosa
        : ballShape == 9 ? &c->diamond
        : &c->sphere;
    float rot9[9];
    quat_to_mat3(&scene[3], rot9);
    draw_mesh(c, cmd, ballMesh, bx, by, bz, rot9, ballR * 2.0f, ballR * 2.0f, ballR * 2.0f, bcr, bcg, bcb, 0.22f, 0.95f, 0.8f, 1.0f, 1.0f);

    // 引擎 1.0 debug_lines：每 6 个 float 一条线段（渲染为细长方块，与 GLES 路径同构）
    if (lines && lineCount >= 6) {
        int segs = lineCount / 6;
        if (segs > 2048) segs = 2048;
        for (int i = 0; i < segs; i++) {
            const float* l = lines + i * 6;
            float dx = l[3] - l[0], dy = l[4] - l[1], dz = l[5] - l[2];
            float len = std::sqrt(dx * dx + dy * dy + dz * dz);
            if (!(len > 1e-4f)) continue;
            float ax = dx / len, ay = dy / len, az = dz / len;
            float ux = 0.0f, uy = 1.0f, uz = 0.0f;
            if (std::fabs(ay) > 0.95f) { ux = 1.0f; uy = 0.0f; uz = 0.0f; }
            float zx = ay * uz - az * uy, zy = az * ux - ax * uz, zz = ax * uy - ay * ux;
            float zl = std::sqrt(zx * zx + zy * zy + zz * zz);
            if (!(zl > 1e-4f)) continue;
            zx /= zl; zy /= zl; zz /= zl;
            float yx = zy * az - zz * ay, yy = zz * ax - zx * az, yz = zx * ay - zy * ax;
            float lr[9] = {ax, ay, az, yx, yy, yz, zx, zy, zz};
            draw_mesh(c, cmd, &c->cube, (l[0] + l[3]) * 0.5f, (l[1] + l[4]) * 0.5f, (l[2] + l[5]) * 0.5f,
                      lr, len, 0.018f, 0.018f, 0.25f, 1.0f, 0.55f, 1.4f, 0.1f, 0.0f, 1.0f, 0.0f);
        }
    }


    // 5) 透明物体（地面阴影圆盘 + alpha<1 的模组表面），统一放到不透明之后混合
    float hFactor = (by - ballR) / 1.0f;
    if (hFactor < 0.0f) hFactor = 0.0f;
    if (hFactor > 1.0f) hFactor = 1.0f;
    float shadowD = ballR * 2.5f * (1.0f - 0.25f * hFactor);
    gStart = cur;
    put_inst(ibase, &cur, bx, 0.02f, bz, shadowD, 1.0f, shadowD, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.42f - 0.18f * hFactor, 0.0f, 0.0f);
    for (int shapeGroup = 1; shapeGroup <= 4; shapeGroup++) {
        int shape = shapeGroup == 4 ? SURF_BOX : shapeGroup - 1; // 1=sphere,2=plane,3=disc,4=box
        const Mesh* m = shape == SURF_SPHERE ? &c->sphere : shape == SURF_PLANE ? &c->plane : shape == SURF_DISC ? &c->disc : &c->cube;
        uint32_t sStart = cur;
        for (int i = 0; i < surfCount; i++) {
            const float* s = &scene[SCENE_SURF_OFF + i * SURF_STRIDE];
            if ((int) s[3] == shape && s[13] < 0.999f) {
                put_inst(ibase, &cur, s[0], s[1], s[2], s[4], s[5], s[6], s[7], s[8], s[9], s[10] * glowScale, s[11], s[12], s[13], s[14], 1.0f);
            }
        }
        if (shapeGroup == 1) {
            // 先画阴影，再画透明球体
            draw_instances(c, cmd, c->instBlendPipe, &c->disc, gStart, 1);
            draw_instances(c, cmd, c->instBlendPipe, &c->sphere, sStart, cur - sStart);
        } else {
            draw_instances(c, cmd, c->instBlendPipe, m, sStart, cur - sStart);
        }
    }

    vkCmdEndRenderPass(cmd);
}

static void update_camera(Ctx* c, float aspect, const float* scene) {
    CameraUBO fallback;
    CameraUBO* u = c->cameraMapped ? reinterpret_cast<CameraUBO*>(c->cameraMapped) : &fallback;
    std::memset(u, 0, sizeof(CameraUBO));
    build_camera(u, aspect);
    float glow = c->glow;
    if (glow < 0.0f) glow = 0.0f;
    int n = 0;
    if (scene && glow > 0.001f) {
        u->lPos[n][0] = scene[0];
        u->lPos[n][1] = scene[1];
        u->lPos[n][2] = scene[2];
        u->lPos[n][3] = 5.6f;
        u->lCol[n][0] = 0.50f;
        u->lCol[n][1] = 0.80f;
        u->lCol[n][2] = 1.0f;
        n++;
        float lr = scene[10], lg = scene[11], lb = scene[12];
        if (lr + lg + lb < 0.02f) { lr = 0.30f; lg = 0.90f; lb = 1.0f; }
        u->lPos[n][0] = scene[7];
        u->lPos[n][1] = 0.5f;
        u->lPos[n][2] = -0.9f;
        u->lPos[n][3] = 4.4f;
        u->lCol[n][0] = 0.30f + 0.70f * lr;
        u->lCol[n][1] = 0.30f + 0.70f * lg;
        u->lCol[n][2] = 0.30f + 0.70f * lb;
        n++;
        int pcount = (int) scene[9];
        if (pcount > MAX_PARTICLES) pcount = MAX_PARTICLES;
        int pick[4] = {-1, -1, -1, -1};
        float pickS[4] = {-1.0f, -1.0f, -1.0f, -1.0f};
        for (int i = 0; i < pcount; i++) {
            const float* p = &scene[SCENE_PARTICLE_OFF + i * 8];
            float s = p[3];
            if (s <= pickS[3]) continue;
            for (int k = 0; k < 4; k++) {
                if (s > pickS[k]) {
                    for (int j = 3; j > k; j--) {
                        pickS[j] = pickS[j - 1];
                        pick[j] = pick[j - 1];
                    }
                    pickS[k] = s;
                    pick[k] = i;
                    break;
                }
            }
        }
        for (int k = 0; k < 4 && n < 6; k++) {
            if (pick[k] < 0) continue;
            const float* p = &scene[SCENE_PARTICLE_OFF + pick[k] * 8];
            u->lPos[n][0] = p[0];
            u->lPos[n][1] = p[1];
            u->lPos[n][2] = p[2];
            u->lPos[n][3] = 2.8f + pickS[k] * 6.0f;
            u->lCol[n][0] = p[4];
            u->lCol[n][1] = p[5];
            u->lCol[n][2] = p[6];
            n++;
        }
    }
    u->lInfo[0] = glow;
    u->lInfo[1] = (float) n;
    float specScale = 1.0f;
    if (scene && std::isfinite(scene[SCENE_TAIL + 17])) {
        specScale = scene[SCENE_TAIL + 17];
        if (specScale < 0.0f) specScale = 0.0f;
        if (specScale > 2.0f) specScale = 2.0f;
    }
    u->lInfo[2] = specScale;
    if (!c->cameraMapped) {
        void* p = nullptr;
        if (vkMapMemory(c->device, c->cameraMem, 0, sizeof(CameraUBO), 0, &p) == VK_SUCCESS) {
            std::memcpy(p, u, sizeof(CameraUBO));
            vkUnmapMemory(c->device, c->cameraMem);
        }
    }
}

#ifndef VK_OFFSCREEN_TEST
static void destroy_swapchain_res(Ctx* c) {
    for (size_t i = 0; i < c->framebuffers.size(); i++) {
        if (c->framebuffers[i]) vkDestroyFramebuffer(c->device, c->framebuffers[i], nullptr);
    }
    c->framebuffers.clear();
    for (size_t i = 0; i < c->imageViews.size(); i++) {
        if (c->imageViews[i]) vkDestroyImageView(c->device, c->imageViews[i], nullptr);
    }
    c->imageViews.clear();
    c->images.clear();
    for (size_t i = 0; i < c->renderDone.size(); i++) {
        if (c->renderDone[i]) vkDestroySemaphore(c->device, c->renderDone[i], nullptr);
    }
    c->renderDone.clear();
    if (c->msaaColorView) {
        vkDestroyImageView(c->device, c->msaaColorView, nullptr);
        c->msaaColorView = VK_NULL_HANDLE;
    }
    if (c->msaaColorImage) {
        vkDestroyImage(c->device, c->msaaColorImage, nullptr);
        c->msaaColorImage = VK_NULL_HANDLE;
    }
    if (c->msaaColorMem) {
        vkFreeMemory(c->device, c->msaaColorMem, nullptr);
        c->msaaColorMem = VK_NULL_HANDLE;
    }
    if (c->depthView) {
        vkDestroyImageView(c->device, c->depthView, nullptr);
        c->depthView = VK_NULL_HANDLE;
    }
    if (c->depthImage) {
        vkDestroyImage(c->device, c->depthImage, nullptr);
        c->depthImage = VK_NULL_HANDLE;
    }
    if (c->depthMem) {
        vkFreeMemory(c->device, c->depthMem, nullptr);
        c->depthMem = VK_NULL_HANDLE;
    }
    if (c->swapchain) {
        vkDestroySwapchainKHR(c->device, c->swapchain, nullptr);
        c->swapchain = VK_NULL_HANDLE;
    }
    c->imageCount = 0;
}

static int create_swapchain(Ctx* c, int wantW, int wantH) {
    destroy_swapchain_res(c);
    VkSurfaceCapabilitiesKHR caps;
    if (vkGetPhysicalDeviceSurfaceCapabilitiesKHR(c->phys, c->surface, &caps) != VK_SUCCESS) return 0;
    VkExtent2D ext;
    VkSurfaceTransformFlagBitsKHR preTransform;
    bool hasCurrentExtent = caps.currentExtent.width != 0xFFFFFFFFu && caps.currentExtent.width > 0 && caps.currentExtent.height > 0;
    if ((caps.supportedTransforms & VK_SURFACE_TRANSFORM_IDENTITY_BIT_KHR) != 0) {
        preTransform = VK_SURFACE_TRANSFORM_IDENTITY_BIT_KHR;
        if (hasCurrentExtent) ext = caps.currentExtent;
        else {
            ext.width = (uint32_t) wantW;
            ext.height = (uint32_t) wantH;
        }
    } else {
        preTransform = caps.currentTransform;
        if (hasCurrentExtent) ext = caps.currentExtent;
        else {
            ext.width = (uint32_t) wantW;
            ext.height = (uint32_t) wantH;
        }
    }
    if (ext.width < caps.minImageExtent.width) ext.width = caps.minImageExtent.width;
    if (ext.width > caps.maxImageExtent.width) ext.width = caps.maxImageExtent.width;
    if (ext.height < caps.minImageExtent.height) ext.height = caps.minImageExtent.height;
    if (ext.height > caps.maxImageExtent.height) ext.height = caps.maxImageExtent.height;
    if (ext.width == 0 || ext.height == 0) return 0;
    uint32_t count = caps.minImageCount + 1;
    if (caps.maxImageCount > 0 && count > caps.maxImageCount) count = caps.maxImageCount;
    VkSwapchainCreateInfoKHR ci;
    std::memset(&ci, 0, sizeof(ci));
    ci.sType = VK_STRUCTURE_TYPE_SWAPCHAIN_CREATE_INFO_KHR;
    ci.surface = c->surface;
    ci.minImageCount = count;
    ci.imageFormat = c->colorFormat;
    ci.imageColorSpace = c->colorSpace;
    ci.imageExtent = ext;
    ci.imageArrayLayers = 1;
    ci.imageUsage = VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT;
    ci.imageSharingMode = VK_SHARING_MODE_EXCLUSIVE;
    ci.preTransform = preTransform;
    ci.compositeAlpha = (caps.supportedCompositeAlpha & VK_COMPOSITE_ALPHA_OPAQUE_BIT_KHR) ? VK_COMPOSITE_ALPHA_OPAQUE_BIT_KHR : VK_COMPOSITE_ALPHA_INHERIT_BIT_KHR;
    ci.presentMode = VK_PRESENT_MODE_FIFO_KHR;
    ci.clipped = VK_TRUE;
    if (vkCreateSwapchainKHR(c->device, &ci, nullptr, &c->swapchain) != VK_SUCCESS) return 0;
    if (vkGetSwapchainImagesKHR(c->device, c->swapchain, &c->imageCount, nullptr) != VK_SUCCESS || c->imageCount == 0) return 0;
    c->images.resize(c->imageCount);
    if (vkGetSwapchainImagesKHR(c->device, c->swapchain, &c->imageCount, c->images.data()) != VK_SUCCESS) return 0;
    c->imageViews.resize(c->imageCount, VK_NULL_HANDLE);
    for (uint32_t i = 0; i < c->imageCount; i++) {
        VkImageViewCreateInfo vi;
        std::memset(&vi, 0, sizeof(vi));
        vi.sType = VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO;
        vi.image = c->images[i];
        vi.viewType = VK_IMAGE_VIEW_TYPE_2D;
        vi.format = c->colorFormat;
        vi.subresourceRange.aspectMask = VK_IMAGE_ASPECT_COLOR_BIT;
        vi.subresourceRange.levelCount = 1;
        vi.subresourceRange.layerCount = 1;
        if (vkCreateImageView(c->device, &vi, nullptr, &c->imageViews[i]) != VK_SUCCESS) return 0;
    }
    int msaa = c->samples != VK_SAMPLE_COUNT_1_BIT;
    if (msaa && !create_image(c, ext.width, ext.height, c->colorFormat, VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT, VK_IMAGE_ASPECT_COLOR_BIT, &c->msaaColorImage, &c->msaaColorMem, &c->msaaColorView, c->samples)) return 0;
    if (!create_image(c, ext.width, ext.height, c->depthFormat, VK_IMAGE_USAGE_DEPTH_STENCIL_ATTACHMENT_BIT, VK_IMAGE_ASPECT_DEPTH_BIT, &c->depthImage, &c->depthMem, &c->depthView, c->samples)) return 0;
    c->framebuffers.resize(c->imageCount, VK_NULL_HANDLE);
    for (uint32_t i = 0; i < c->imageCount; i++) {
        VkImageView att[3];
        att[0] = msaa ? c->msaaColorView : c->imageViews[i];
        att[1] = c->depthView;
        att[2] = c->imageViews[i];
        VkFramebufferCreateInfo fi;
        std::memset(&fi, 0, sizeof(fi));
        fi.sType = VK_STRUCTURE_TYPE_FRAMEBUFFER_CREATE_INFO;
        fi.renderPass = c->renderPass;
        fi.attachmentCount = msaa ? 3 : 2;
        fi.pAttachments = att;
        fi.width = ext.width;
        fi.height = ext.height;
        fi.layers = 1;
        if (vkCreateFramebuffer(c->device, &fi, nullptr, &c->framebuffers[i]) != VK_SUCCESS) return 0;
    }
    c->renderDone.resize(c->imageCount, VK_NULL_HANDLE);
    for (uint32_t i = 0; i < c->imageCount; i++) {
        VkSemaphoreCreateInfo si;
        std::memset(&si, 0, sizeof(si));
        si.sType = VK_STRUCTURE_TYPE_SEMAPHORE_CREATE_INFO;
        if (vkCreateSemaphore(c->device, &si, nullptr, &c->renderDone[i]) != VK_SUCCESS) return 0;
    }
    c->width = (int) ext.width;
    c->height = (int) ext.height;
    c->reqWidth = wantW;
    c->reqHeight = wantH;
    c->needRecreate = 0;
    return 1;
}

static int recreate_swapchain(Ctx* c, int w, int h) {
    vkDeviceWaitIdle(c->device);
    return create_swapchain(c, w, h);
}

static int draw_frame_android(Ctx* c, const float* scene, int w, int h, const float* lines = nullptr, int lineCount = 0) {
    if (w <= 0 || h <= 0) return 0;
    if (!c->swapchain || c->needRecreate || w != c->reqWidth || h != c->reqHeight) {
        if (!recreate_swapchain(c, w, h)) return 1;
    }
    uint32_t slot = c->frameSlot;
    vkWaitForFences(c->device, 1, &c->fences[slot], VK_TRUE, UINT64_MAX);
    uint32_t img = 0;
    VkResult ar = vkAcquireNextImageKHR(c->device, c->swapchain, UINT64_MAX, c->imgAvail[slot], VK_NULL_HANDLE, &img);
    if (ar == VK_ERROR_OUT_OF_DATE_KHR) {
        if (!recreate_swapchain(c, w, h)) return 1;
        return 0;
    }
    if (ar != VK_SUCCESS && ar != VK_SUBOPTIMAL_KHR) return 1;
    if (img >= c->imageCount) return 1;
    vkResetFences(c->device, 1, &c->fences[slot]);
    update_camera(c, (float) c->width / (float) c->height, scene);
    VkCommandBuffer cmd = c->cmds[slot];
    vkResetCommandBuffer(cmd, 0);
    VkCommandBufferBeginInfo bi;
    std::memset(&bi, 0, sizeof(bi));
    bi.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO;
    bi.flags = VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT;
    if (vkBeginCommandBuffer(cmd, &bi) != VK_SUCCESS) return 1;
    record_scene(c, cmd, scene, (uint32_t) c->width, (uint32_t) c->height, c->framebuffers[img], lines, lineCount);
    if (vkEndCommandBuffer(cmd) != VK_SUCCESS) return 1;

    VkSemaphore waitSem = c->imgAvail[slot];
    VkSemaphore doneSem = c->renderDone[img];
    VkPipelineStageFlags waitStage = VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT;
    VkSubmitInfo si;
    std::memset(&si, 0, sizeof(si));
    si.sType = VK_STRUCTURE_TYPE_SUBMIT_INFO;
    si.waitSemaphoreCount = 1;
    si.pWaitSemaphores = &waitSem;
    si.pWaitDstStageMask = &waitStage;
    si.commandBufferCount = 1;
    si.pCommandBuffers = &cmd;
    si.signalSemaphoreCount = 1;
    si.pSignalSemaphores = &doneSem;
    if (vkQueueSubmit(c->queue, 1, &si, c->fences[slot]) != VK_SUCCESS) return 1;
    VkPresentInfoKHR pi;
    std::memset(&pi, 0, sizeof(pi));
    pi.sType = VK_STRUCTURE_TYPE_PRESENT_INFO_KHR;
    pi.waitSemaphoreCount = 1;
    pi.pWaitSemaphores = &doneSem;
    pi.swapchainCount = 1;
    pi.pSwapchains = &c->swapchain;
    pi.pImageIndices = &img;
    VkResult pr = vkQueuePresentKHR(c->queue, &pi);
    if (pr == VK_ERROR_OUT_OF_DATE_KHR) {
        c->needRecreate = 1;
    } else if (pr != VK_SUCCESS && pr != VK_SUBOPTIMAL_KHR) {
        return 1;
    }
    c->frameSlot = (slot + 1) % MAX_FRAMES;
    return 0;
}
#else
static int setup_offscreen(Ctx* c, int w, int h) {
    c->colorFormat = VK_FORMAT_R8G8B8A8_UNORM;
    c->depthFormat = choose_depth_format(c->phys);
    if (const char* ms = std::getenv("RIME_MSAA")) c->reqSamples = std::atoi(ms);
    pick_samples(c, c->reqSamples);
    if (!create_render_pass(c)) return 0;
    if (!create_descriptors(c)) return 0;
    if (!create_pipelines(c)) return 0;
    if (!create_meshes(c)) return 0;
    {
        VkCommandPoolCreateInfo cpi;
        std::memset(&cpi, 0, sizeof(cpi));
        cpi.sType = VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO;
        cpi.flags = VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT;
        cpi.queueFamilyIndex = c->queueFamily;
        if (vkCreateCommandPool(c->device, &cpi, nullptr, &c->cmdPool) != VK_SUCCESS) return 0;
        VkCommandBufferAllocateInfo ai;
        std::memset(&ai, 0, sizeof(ai));
        ai.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO;
        ai.commandPool = c->cmdPool;
        ai.level = VK_COMMAND_BUFFER_LEVEL_PRIMARY;
        ai.commandBufferCount = MAX_FRAMES;
        if (vkAllocateCommandBuffers(c->device, &ai, c->cmds) != VK_SUCCESS) return 0;
    }
    int msaa = c->samples != VK_SAMPLE_COUNT_1_BIT;
    if (!create_image(c, (uint32_t) w, (uint32_t) h, c->colorFormat, VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT | VK_IMAGE_USAGE_TRANSFER_SRC_BIT, VK_IMAGE_ASPECT_COLOR_BIT, &c->colorImage, &c->colorMem, &c->colorView)) return 0;
    if (msaa && !create_image(c, (uint32_t) w, (uint32_t) h, c->colorFormat, VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT, VK_IMAGE_ASPECT_COLOR_BIT, &c->msaaColorImage, &c->msaaColorMem, &c->msaaColorView, c->samples)) return 0;
    if (!create_image(c, (uint32_t) w, (uint32_t) h, c->depthFormat, VK_IMAGE_USAGE_DEPTH_STENCIL_ATTACHMENT_BIT, VK_IMAGE_ASPECT_DEPTH_BIT, &c->depthImage, &c->depthMem, &c->depthView, c->samples)) return 0;
    VkImageView att[3];
    att[0] = msaa ? c->msaaColorView : c->colorView;
    att[1] = c->depthView;
    att[2] = c->colorView;
    VkFramebufferCreateInfo fi;
    std::memset(&fi, 0, sizeof(fi));
    fi.sType = VK_STRUCTURE_TYPE_FRAMEBUFFER_CREATE_INFO;
    fi.renderPass = c->renderPass;
    fi.attachmentCount = msaa ? 3 : 2;
    fi.pAttachments = att;
    fi.width = (uint32_t) w;
    fi.height = (uint32_t) h;
    fi.layers = 1;
    if (vkCreateFramebuffer(c->device, &fi, nullptr, &c->framebuffer) != VK_SUCCESS) return 0;
    if (!create_buffer(c, (VkDeviceSize) w * h * 4, VK_BUFFER_USAGE_TRANSFER_DST_BIT, VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT, 1, &c->readbackBuf, &c->readbackMem)) return 0;
    c->width = w;
    c->height = h;
    return 1;
}

static int render_offscreen(Ctx* c, const float* scene, uint8_t* out) {
    update_camera(c, (float) c->width / (float) c->height, scene);
    VkCommandBuffer cmd = c->cmds[0];
    vkResetCommandBuffer(cmd, 0);
    VkCommandBufferBeginInfo bi;
    std::memset(&bi, 0, sizeof(bi));
    bi.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO;
    bi.flags = VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT;
    if (vkBeginCommandBuffer(cmd, &bi) != VK_SUCCESS) return 0;
    record_scene(c, cmd, scene, (uint32_t) c->width, (uint32_t) c->height, c->framebuffer);
    VkImageMemoryBarrier bar;
    std::memset(&bar, 0, sizeof(bar));
    bar.sType = VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER;
    bar.oldLayout = VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL;
    bar.newLayout = VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL;
    bar.srcQueueFamilyIndex = VK_QUEUE_FAMILY_IGNORED;
    bar.dstQueueFamilyIndex = VK_QUEUE_FAMILY_IGNORED;
    bar.image = c->colorImage;
    bar.subresourceRange.aspectMask = VK_IMAGE_ASPECT_COLOR_BIT;
    bar.subresourceRange.levelCount = 1;
    bar.subresourceRange.layerCount = 1;
    bar.srcAccessMask = VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT;
    bar.dstAccessMask = VK_ACCESS_TRANSFER_READ_BIT;
    vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT, VK_PIPELINE_STAGE_TRANSFER_BIT, 0, 0, nullptr, 0, nullptr, 1, &bar);
    VkBufferImageCopy region;
    std::memset(&region, 0, sizeof(region));
    region.imageSubresource.aspectMask = VK_IMAGE_ASPECT_COLOR_BIT;
    region.imageSubresource.layerCount = 1;
    region.imageExtent.width = (uint32_t) c->width;
    region.imageExtent.height = (uint32_t) c->height;
    region.imageExtent.depth = 1;
    vkCmdCopyImageToBuffer(cmd, c->colorImage, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, c->readbackBuf, 1, &region);
    VkMemoryBarrier mb;
    std::memset(&mb, 0, sizeof(mb));
    mb.sType = VK_STRUCTURE_TYPE_MEMORY_BARRIER;
    mb.srcAccessMask = VK_ACCESS_TRANSFER_WRITE_BIT;
    mb.dstAccessMask = VK_ACCESS_HOST_READ_BIT;
    vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_TRANSFER_BIT, VK_PIPELINE_STAGE_HOST_BIT, 0, 1, &mb, 0, nullptr, 0, nullptr);
    if (vkEndCommandBuffer(cmd) != VK_SUCCESS) return 0;
    VkSubmitInfo si;
    std::memset(&si, 0, sizeof(si));
    si.sType = VK_STRUCTURE_TYPE_SUBMIT_INFO;
    si.commandBufferCount = 1;
    si.pCommandBuffers = &cmd;
    if (vkQueueSubmit(c->queue, 1, &si, VK_NULL_HANDLE) != VK_SUCCESS) return 0;
    vkQueueWaitIdle(c->queue);
    void* p = nullptr;
    vkMapMemory(c->device, c->readbackMem, 0, (VkDeviceSize) c->width * c->height * 4, 0, &p);
    std::memcpy(out, p, (size_t) c->width * c->height * 4);
    vkUnmapMemory(c->device, c->readbackMem);
    return 1;
}
#endif

static int init_common(Ctx* c) {
    if (!create_render_pass(c)) return 0;
    if (!create_descriptors(c)) return 0;
    if (!create_pipelines(c)) return 0;
    if (!create_meshes(c)) return 0;
    VkCommandPoolCreateInfo cpi;
    std::memset(&cpi, 0, sizeof(cpi));
    cpi.sType = VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO;
    cpi.flags = VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT;
    cpi.queueFamilyIndex = c->queueFamily;
    if (vkCreateCommandPool(c->device, &cpi, nullptr, &c->cmdPool) != VK_SUCCESS) return 0;
    VkCommandBufferAllocateInfo ai;
    std::memset(&ai, 0, sizeof(ai));
    ai.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO;
    ai.commandPool = c->cmdPool;
    ai.level = VK_COMMAND_BUFFER_LEVEL_PRIMARY;
    ai.commandBufferCount = MAX_FRAMES;
    if (vkAllocateCommandBuffers(c->device, &ai, c->cmds) != VK_SUCCESS) return 0;
#ifndef VK_OFFSCREEN_TEST
    for (int i = 0; i < MAX_FRAMES; i++) {
        VkSemaphoreCreateInfo si;
        std::memset(&si, 0, sizeof(si));
        si.sType = VK_STRUCTURE_TYPE_SEMAPHORE_CREATE_INFO;
        if (vkCreateSemaphore(c->device, &si, nullptr, &c->imgAvail[i]) != VK_SUCCESS) return 0;
        VkFenceCreateInfo fi;
        std::memset(&fi, 0, sizeof(fi));
        fi.sType = VK_STRUCTURE_TYPE_FENCE_CREATE_INFO;
        fi.flags = VK_FENCE_CREATE_SIGNALED_BIT;
        if (vkCreateFence(c->device, &fi, nullptr, &c->fences[i]) != VK_SUCCESS) return 0;
    }
#endif
    return 1;
}

static void destroy_mesh(Ctx* c, Mesh* m) {
    if (m->vb) vkDestroyBuffer(c->device, m->vb, nullptr);
    if (m->vbMem) vkFreeMemory(c->device, m->vbMem, nullptr);
    if (m->ib) vkDestroyBuffer(c->device, m->ib, nullptr);
    if (m->ibMem) vkFreeMemory(c->device, m->ibMem, nullptr);
    std::memset(m, 0, sizeof(Mesh));
}

static void destroy_all(Ctx* c) {
    if (c->device && c->queue) vkDeviceWaitIdle(c->device);
#ifndef VK_OFFSCREEN_TEST
    if (c->device) destroy_swapchain_res(c);
    for (int i = 0; i < MAX_FRAMES; i++) {
        if (c->imgAvail[i]) vkDestroySemaphore(c->device, c->imgAvail[i], nullptr);
        if (c->fences[i]) vkDestroyFence(c->device, c->fences[i], nullptr);
    }
#else
    if (c->device) {
        if (c->framebuffer) vkDestroyFramebuffer(c->device, c->framebuffer, nullptr);
        if (c->msaaColorView) vkDestroyImageView(c->device, c->msaaColorView, nullptr);
        if (c->msaaColorImage) vkDestroyImage(c->device, c->msaaColorImage, nullptr);
        if (c->msaaColorMem) vkFreeMemory(c->device, c->msaaColorMem, nullptr);
        if (c->colorView) vkDestroyImageView(c->device, c->colorView, nullptr);
        if (c->colorImage) vkDestroyImage(c->device, c->colorImage, nullptr);
        if (c->colorMem) vkFreeMemory(c->device, c->colorMem, nullptr);
        if (c->depthView) vkDestroyImageView(c->device, c->depthView, nullptr);
        if (c->depthImage) vkDestroyImage(c->device, c->depthImage, nullptr);
        if (c->depthMem) vkFreeMemory(c->device, c->depthMem, nullptr);
        if (c->readbackBuf) vkDestroyBuffer(c->device, c->readbackBuf, nullptr);
        if (c->readbackMem) vkFreeMemory(c->device, c->readbackMem, nullptr);
    }
#endif
    if (c->device) {
        destroy_mesh(c, &c->cube);
        destroy_mesh(c, &c->sphere);
        destroy_mesh(c, &c->plane);
        destroy_mesh(c, &c->disc);
        destroy_mesh(c, &c->octa);
        destroy_mesh(c, &c->torus);
        destroy_mesh(c, &c->cylinder);
        destroy_mesh(c, &c->cone);
        destroy_mesh(c, &c->capsule);
        destroy_mesh(c, &c->star);
        destroy_mesh(c, &c->icosa);
        destroy_mesh(c, &c->diamond);
        if (c->instVb) vkDestroyBuffer(c->device, c->instVb, nullptr);
        if (c->instMem) {
            if (c->instMapped) vkUnmapMemory(c->device, c->instMem);
            vkFreeMemory(c->device, c->instMem, nullptr);
        }
        if (c->cameraBuf) vkDestroyBuffer(c->device, c->cameraBuf, nullptr);
        if (c->cameraMem) {
            if (c->cameraMapped) vkUnmapMemory(c->device, c->cameraMem);
            vkFreeMemory(c->device, c->cameraMem, nullptr);
        }
        if (c->descPool) vkDestroyDescriptorPool(c->device, c->descPool, nullptr);
        if (c->setLayout) vkDestroyDescriptorSetLayout(c->device, c->setLayout, nullptr);
        if (c->objPipe) vkDestroyPipeline(c->device, c->objPipe, nullptr);
        if (c->floorPipe) vkDestroyPipeline(c->device, c->floorPipe, nullptr);
        if (c->bgPipe) vkDestroyPipeline(c->device, c->bgPipe, nullptr);
        if (c->objLayout) vkDestroyPipelineLayout(c->device, c->objLayout, nullptr);
        if (c->bgLayout) vkDestroyPipelineLayout(c->device, c->bgLayout, nullptr);
        if (c->renderPass) vkDestroyRenderPass(c->device, c->renderPass, nullptr);
        if (c->cmdPool) vkDestroyCommandPool(c->device, c->cmdPool, nullptr);
        vkDestroyDevice(c->device, nullptr);
    }
#ifndef VK_OFFSCREEN_TEST
    if (c->surface) vkDestroySurfaceKHR(c->instance, c->surface, nullptr);
#endif
    if (c->instance) vkDestroyInstance(c->instance, nullptr);
#ifndef VK_OFFSCREEN_TEST
    if (c->window) ANativeWindow_release(c->window);
#endif
}

#ifndef VK_OFFSCREEN_TEST
static int init_android(Ctx* c) {
    if (!create_instance(c)) return 0;
    if (!create_surface(c)) return 0;
    if (!pick_device(c)) return 0;
    pick_samples(c, c->reqSamples);
    if (!choose_surface_format(c)) return 0;
    c->depthFormat = choose_depth_format(c->phys);
    if (!create_device(c)) return 0;
    return init_common(c);
}

extern "C" JNIEXPORT jlong JNICALL Java_com_rimebreakout_VulkanNative_create(JNIEnv* env, jclass, jobject surface, jint samples) {
    if (!surface) return 0;
    ANativeWindow* win = ANativeWindow_fromSurface(env, surface);
    if (!win) return 0;
    Ctx* c = new Ctx();
    c->window = win;
    c->reqSamples = (int) samples;
    if (!init_android(c)) {
        VKLOG("vulkan init failed");
        destroy_all(c);
        delete c;
        return 0;
    }
    return (jlong) (intptr_t) c;
}

extern "C" JNIEXPORT jint JNICALL Java_com_rimebreakout_VulkanNative_render(JNIEnv* env, jclass, jlong handle, jfloatArray scene, jfloatArray lines, jint lineCount, jint w, jint h) {
    if (!handle || !scene) return 1;
    if (env->GetArrayLength(scene) < SCENE_FLOATS) return 1;
    float buf[SCENE_FLOATS];
    env->GetFloatArrayRegion(scene, 0, SCENE_FLOATS, buf);
    Ctx* c = (Ctx*) (intptr_t) handle;
    const float* lptr = nullptr;
    int lcount = 0;
    if (lines && lineCount >= 6 && c) {
        jint avail = env->GetArrayLength(lines);
        jint n = lineCount < avail ? lineCount : avail;
        if (n > 16384) n = 16384;
        n -= n % 6;
        if (n >= 6) {
            if ((int) c->linesBuf.size() < (int) n) c->linesBuf.resize((size_t) n);
            env->GetFloatArrayRegion(lines, 0, n, c->linesBuf.data());
            lptr = c->linesBuf.data();
            lcount = (int) n;
        }
    }
    return draw_frame_android(c, buf, (int) w, (int) h, lptr, lcount);
}

extern "C" JNIEXPORT void JNICALL Java_com_rimebreakout_VulkanNative_setLighting(JNIEnv*, jclass, jlong handle, jfloat glow) {
    if (!handle) return;
    Ctx* c = (Ctx*) (intptr_t) handle;
    c->glow = glow > 0.0f ? glow : 0.0f;
}

extern "C" JNIEXPORT void JNICALL Java_com_rimebreakout_VulkanNative_destroy(JNIEnv*, jclass, jlong handle) {
    if (!handle) return;
    Ctx* c = (Ctx*) (intptr_t) handle;
    destroy_all(c);
    delete c;
}
#else
static void build_demo_scene(float* s) {
    std::memset(s, 0, SCENE_FLOATS * sizeof(float));
    s[0] = -1.1f;
    s[1] = 0.26f;
    s[2] = -3.4f;
    float ax[3] = {26.9f, 0.0f, 7.69f};
    vnorm(ax);
    float ang = 2.3f;
    float sh = std::sin(ang * 0.5f);
    s[3] = std::cos(ang * 0.5f);
    s[4] = ax[0] * sh;
    s[5] = ax[1] * sh;
    s[6] = ax[2] * sh;
    s[7] = 0.35f;
    s[10] = 0.30f; s[11] = 0.90f; s[12] = 1.0f;
    static const float demo_bricks[22][7] = {
        {-3.6000f, 0.4200f, -5.6000f, 1.0f, 0.5750f, 0.3056f, 0.9599f},
        {-1.8000f, 0.4200f, -5.6000f, 1.0f, 0.2788f, 0.2488f, 0.9869f},
        {-0.9000f, 0.4200f, -5.6000f, 1.0f, 0.2342f, 0.6206f, 0.9792f},
        {0.0000f, 0.4200f, -5.6000f, 1.0f, 0.1461f, 0.1665f, 0.9824f},
        {0.9000f, 0.4200f, -5.6000f, 1.0f, 0.1570f, 0.3086f, 0.8823f},
        {1.8000f, 0.4200f, -5.6000f, 1.0f, 0.4242f, 0.9546f, 0.0662f},
        {2.7000f, 0.4200f, -5.6000f, 1.0f, 0.6548f, 0.9290f, 0.0517f},
        {3.6000f, 0.4200f, -5.6000f, 1.0f, 0.9585f, 0.2999f, 0.9754f},
        {-2.7000f, 0.4200f, -6.3600f, 2.0f, 0.9994f, 0.4827f, 0.0685f},
        {-1.8000f, 0.4200f, -6.3600f, 2.0f, 0.1124f, 0.8926f, 0.9410f},
        {-0.9000f, 0.4200f, -6.3600f, 2.0f, 0.1943f, 0.9341f, 0.6911f},
        {0.0000f, 0.4200f, -6.3600f, 2.0f, 0.4947f, 0.0632f, 0.9407f},
        {0.9000f, 0.4200f, -6.3600f, 2.0f, 0.6604f, 0.0989f, 0.8946f},
        {1.8000f, 0.4200f, -6.3600f, 2.0f, 0.5048f, 0.8839f, 0.2770f},
        {2.7000f, 0.4200f, -6.3600f, 2.0f, 0.4860f, 0.2583f, 0.9814f},
        {3.6000f, 0.4200f, -6.3600f, 2.0f, 0.7658f, 0.1495f, 0.9322f},
        {-2.7000f, 0.4200f, -7.1200f, 1.0f, 0.5161f, 0.9419f, 0.1994f},
        {-1.8000f, 0.4200f, -7.1200f, 1.0f, 0.1220f, 0.5809f, 0.9169f},
        {-0.9000f, 0.4200f, -7.1200f, 1.0f, 0.1216f, 0.8956f, 0.7508f},
        {0.9000f, 0.4200f, -7.1200f, 1.0f, 0.9529f, 0.1212f, 0.9152f},
        {1.8000f, 0.4200f, -7.1200f, 1.0f, 0.6354f, 0.2788f, 0.9230f},
        {2.7000f, 0.4200f, -7.1200f, 1.0f, 0.9674f, 0.7395f, 0.2233f},
    };
    int nb = 0;
    for (int i = 0; i < 22; i++) {
        float* b = &s[SCENE_BRICK_OFF + nb * BRICK_STRIDE];
        b[0] = demo_bricks[i][0];
        b[1] = demo_bricks[i][1];
        b[2] = demo_bricks[i][2];
        b[3] = demo_bricks[i][3];
        b[4] = demo_bricks[i][4];
        b[5] = demo_bricks[i][5];
        b[6] = demo_bricks[i][6];
        nb++;
    }
    s[8] = (float) nb;
    int np = 0;
    float pc[3] = {0.10f, 0.82f, 1.0f};
    unsigned int st = 4u;
    for (int i = 0; i < 12; i++) {
        st = st * 1664525u + 1013904223u;
        float a = (float) ((st >> 8) & 0xFFFF) / 65536.0f;
        st = st * 1664525u + 1013904223u;
        float b = (float) ((st >> 8) & 0xFFFF) / 65536.0f;
        st = st * 1664525u + 1013904223u;
        float c = (float) ((st >> 8) & 0xFFFF) / 65536.0f;
        float* p = &s[SCENE_PARTICLE_OFF + np * 8];
        p[0] = -2.7f + (a - 0.5f) * 1.2f;
        p[1] = 0.55f + c * 0.9f;
        p[2] = -5.6f + (b - 0.5f) * 0.7f;
        p[3] = 0.06f + b * 0.09f;
        p[4] = pc[0] * 1.1f;
        p[5] = pc[1] * 1.1f;
        p[6] = pc[2] * 1.1f;
        np++;
    }
    s[9] = (float) np;
}


static void render_bench_once(Ctx* c, const float* scene) {
    update_camera(c, (float) c->width / (float) c->height, scene);
    VkCommandBuffer cmd = c->cmds[0];
    vkResetCommandBuffer(cmd, 0);
    VkCommandBufferBeginInfo bi;
    std::memset(&bi, 0, sizeof(bi));
    bi.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO;
    vkBeginCommandBuffer(cmd, &bi);
    record_scene(c, cmd, scene, (uint32_t) c->width, (uint32_t) c->height, c->framebuffer);
    vkEndCommandBuffer(cmd);
    VkSubmitInfo si;
    std::memset(&si, 0, sizeof(si));
    si.sType = VK_STRUCTURE_TYPE_SUBMIT_INFO;
    si.commandBufferCount = 1;
    si.pCommandBuffers = &cmd;
    vkQueueSubmit(c->queue, 1, &si, VK_NULL_HANDLE);
    vkQueueWaitIdle(c->queue);
}

static void run_stress_bench(Ctx* c, int frames) {
    float scene[SCENE_FLOATS];
    std::memset(scene, 0, sizeof(scene));
    scene[0] = 0.0f; scene[1] = 0.26f; scene[2] = -3.4f;
    scene[3] = 1.0f;
    scene[7] = 0.0f;
    for (int i = 0; i < MAX_BRICKS; i++) {
        float* b = &scene[SCENE_BRICK_OFF + i * BRICK_STRIDE];
        b[0] = -3.5f + (i % 8) * 1.0f; b[1] = 0.42f; b[2] = -5.6f - (i / 8) * 0.8f;
        b[3] = 2.0f; b[4] = 0.3f + 0.01f * i; b[5] = 0.5f; b[6] = 0.9f;
    }
    scene[8] = (float) MAX_BRICKS;
    for (int i = 0; i < MAX_PARTICLES; i++) {
        float* p = &scene[SCENE_PARTICLE_OFF + i * 8];
        p[0] = -3.5f + ((i * 37) % 70) * 0.1f; p[1] = 0.6f + ((i * 13) % 40) * 0.05f; p[2] = -5.0f - (i % 40) * 0.08f;
        p[3] = 0.12f; p[4] = 0.2f; p[5] = 0.8f; p[6] = 1.0f;
    }
    scene[9] = (float) MAX_PARTICLES;
    for (int i = 0; i < MAX_SURFACES; i++) {
        float* q = &scene[SCENE_SURF_OFF + i * SURF_STRIDE];
        q[0] = -3.0f + (i % 12) * 0.55f; q[1] = 1.2f + (i / 12) * 0.4f; q[2] = -3.0f - (i % 5) * 0.5f;
        q[3] = (float) (i % 4);
        q[4] = 0.2f; q[5] = 0.2f; q[6] = 0.2f;
        q[7] = 0.2f; q[8] = 0.9f; q[9] = 0.8f; q[10] = 1.2f; q[11] = 0.3f; q[12] = 0.2f; q[13] = 1.0f;
    }
    scene[SCENE_SURF_COUNT] = (float) MAX_SURFACES;
    scene[SCENE_TAIL + 0] = 1.0f; scene[SCENE_TAIL + 3] = 0.008f; scene[SCENE_TAIL + 4] = 0.018f; scene[SCENE_TAIL + 5] = 0.05f;
    scene[SCENE_TAIL + 6] = 0.055f; scene[SCENE_TAIL + 7] = 0.018f; scene[SCENE_TAIL + 8] = 0.10f; scene[SCENE_TAIL + 9] = 1.0f;
    for (int i = 0; i < 8; i++) render_bench_once(c, scene);
    struct timespec t0, t1;
    clock_gettime(CLOCK_MONOTONIC, &t0);
    for (int i = 0; i < frames; i++) render_bench_once(c, scene);
    clock_gettime(CLOCK_MONOTONIC, &t1);
    double ms = ((t1.tv_sec - t0.tv_sec) * 1e9 + (t1.tv_nsec - t0.tv_nsec)) / 1e6 / frames;
    std::printf("stress bench: %d frames, avg %.3f ms/frame (%.1f FPS)\n", frames, ms, 1000.0 / ms);
}


static void run_cpu_bench(Ctx* c, int iters) {
    float scene[SCENE_FLOATS];
    std::memset(scene, 0, sizeof(scene));
    scene[3] = 1.0f;
    for (int i = 0; i < MAX_BRICKS; i++) {
        float* b = &scene[SCENE_BRICK_OFF + i * BRICK_STRIDE];
        b[0] = -3.5f + (i % 8) * 1.0f; b[1] = 0.42f; b[2] = -5.6f - (i / 8) * 0.8f; b[3] = 2.0f;
        b[4] = 0.4f; b[5] = 0.6f; b[6] = 0.9f;
    }
    scene[8] = (float) MAX_BRICKS;
    for (int i = 0; i < MAX_PARTICLES; i++) {
        float* p = &scene[SCENE_PARTICLE_OFF + i * 8];
        p[0] = -3.0f + ((i * 37) % 60) * 0.1f; p[1] = 0.6f + (i % 30) * 0.05f; p[2] = -4.0f - (i % 20) * 0.1f;
        p[3] = 0.1f; p[4] = 0.3f; p[5] = 0.9f; p[6] = 1.0f;
    }
    scene[9] = (float) MAX_PARTICLES;
    for (int i = 0; i < MAX_SURFACES; i++) {
        float* q = &scene[SCENE_SURF_OFF + i * SURF_STRIDE];
        q[0] = -3.0f + (i % 12) * 0.5f; q[1] = 1.4f + (i / 12) * 0.3f; q[2] = -3.0f - (i % 5) * 0.5f;
        q[3] = (float) (i % 4); q[4] = q[5] = q[6] = 0.2f;
        q[7] = 0.3f; q[8] = 0.9f; q[9] = 0.8f; q[10] = 1.4f; q[13] = 1.0f;
    }
    scene[SCENE_SURF_COUNT] = (float) MAX_SURFACES;
    scene[SCENE_TAIL] = 1.0f;
    VkCommandBuffer cmd = c->cmds[0];
    for (int k = 0; k < 50; k++) {
        vkResetCommandBuffer(cmd, 0);
        VkCommandBufferBeginInfo bi; std::memset(&bi, 0, sizeof(bi)); bi.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO;
        vkBeginCommandBuffer(cmd, &bi);
        record_scene(c, cmd, scene, (uint32_t) c->width, (uint32_t) c->height, c->framebuffer);
        vkEndCommandBuffer(cmd);
    }
    struct timespec t0, t1;
    clock_gettime(CLOCK_MONOTONIC, &t0);
    for (int k = 0; k < iters; k++) {
        vkResetCommandBuffer(cmd, 0);
        VkCommandBufferBeginInfo bi; std::memset(&bi, 0, sizeof(bi)); bi.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO;
        vkBeginCommandBuffer(cmd, &bi);
        record_scene(c, cmd, scene, (uint32_t) c->width, (uint32_t) c->height, c->framebuffer);
        vkEndCommandBuffer(cmd);
    }
    clock_gettime(CLOCK_MONOTONIC, &t1);
    double us = ((t1.tv_sec - t0.tv_sec) * 1e9 + (t1.tv_nsec - t0.tv_nsec)) / 1e3 / iters;
    std::printf("cpu record bench: avg %.1f us/frame over %d frames\n", us, iters);
}

int main(int argc, char** argv) {
    const char* outPath = argc > 1 ? argv[1] : "vk_preview.ppm";
    int W = argc > 2 ? std::atoi(argv[2]) : 1600;
    int H = argc > 3 ? std::atoi(argv[3]) : 720;
    float glowArg = argc > 4 ? (float) std::atof(argv[4]) : 1.0f;
    int useSurf = argc > 5 && std::strcmp(argv[5], "surf") == 0;
    int useSky = argc > 5 && std::strcmp(argv[5], "sky") == 0;
    Ctx* c = new Ctx();
    c->glow = glowArg;
    if (!create_instance(c) || !pick_device(c) || !create_device(c)) {
        std::fprintf(stderr, "vk init failed\n");
        return 1;
    }
    if (!setup_offscreen(c, W, H)) {
        std::fprintf(stderr, "vk offscreen setup failed\n");
        return 2;
    }
    static float scene[SCENE_FLOATS];
    build_demo_scene(scene);
    if (argc > 5 && std::strcmp(argv[5], "cpu") == 0) {
        run_cpu_bench(c, argc > 6 ? std::atoi(argv[6]) : 500);
        destroy_all(c); delete c; return 0;
    }
    if (argc > 5 && std::strcmp(argv[5], "bench") == 0) {
        run_stress_bench(c, argc > 6 ? std::atoi(argv[6]) : 200);
        destroy_all(c); delete c; return 0;
    }
    scene[SCENE_TAIL + 0] = 1.0f;
    scene[SCENE_TAIL + 3] = 0.008f;
    scene[SCENE_TAIL + 4] = 0.018f;
    scene[SCENE_TAIL + 5] = 0.05f;
    scene[SCENE_TAIL + 6] = 0.055f;
    scene[SCENE_TAIL + 7] = 0.018f;
    scene[SCENE_TAIL + 8] = 0.10f;
    scene[SCENE_TAIL + 9] = 1.0f;
    scene[SCENE_TAIL + 12] = 0.04f;
    scene[SCENE_TAIL + 13] = 0.13f;
    scene[SCENE_TAIL + 14] = 0.26f;
    // 离屏测试参数覆盖：用于自检球体形状 / 半径 / 颜色渲染
    if (const char* v = std::getenv("RIME_BALL_SHAPE")) scene[SCENE_TAIL + 2] = (float) std::atoi(v);
    if (const char* v = std::getenv("RIME_BALL_RADIUS")) scene[SCENE_TAIL + 1] = (float) std::atof(v);
    if (const char* v = std::getenv("RIME_PADDLE_HALF_X")) scene[SCENE_TAIL + 16] = (float) std::atof(v);
    scene[SCENE_TAIL + 17] = 1.0f;
    if (const char* v = std::getenv("RIME_SPECULAR")) scene[SCENE_TAIL + 17] = (float) std::atof(v);
    if (const char* v = std::getenv("RIME_BALL_COLOR")) {
        float r = 0.86f, g = 0.95f, b = 1.0f;
        if (std::sscanf(v, "%f,%f,%f", &r, &g, &b) == 3) {
            scene[SCENE_TAIL + 10] = r;
            scene[SCENE_TAIL + 11] = g;
            scene[SCENE_TAIL + 15] = b;
        }
    }
    if (const char* v = std::getenv("RIME_BALL_POS")) {
        float x = scene[0], y = scene[1], z = scene[2];
        if (std::sscanf(v, "%f,%f,%f", &x, &y, &z) == 3) {
            scene[0] = x; scene[1] = y; scene[2] = z;
        }
    }
    if (useSky) {
        scene[SCENE_TAIL + 3] = 0.05f;
        scene[SCENE_TAIL + 4] = 0.01f;
        scene[SCENE_TAIL + 5] = 0.12f;
        scene[SCENE_TAIL + 6] = 0.16f;
        scene[SCENE_TAIL + 7] = 0.04f;
        scene[SCENE_TAIL + 8] = 0.24f;
    }
    if (useSurf || useSky) {
        int sn = 0;
        float sx[4] = {-1.6f, 0.0f, 1.6f, -1.0f};
        float sy[4] = {0.9f, 0.7f, 0.9f, 2.0f};
        float sz[4] = {-3.2f, -2.6f, -3.2f, -5.5f};
        for (int i = 0; i < 4; i++) {
            float* q = &scene[SCENE_SURF_OFF + sn * SURF_STRIDE];
            q[0] = sx[i];
            q[1] = sy[i];
            q[2] = sz[i];
            q[3] = (float) (i == 3 ? SURF_SPHERE : SURF_BOX);
            q[4] = 0.32f;
            q[5] = 0.32f;
            q[6] = 0.32f;
            q[7] = 0.2f + 0.2f * (float) i;
            q[8] = 0.9f - 0.25f * (float) i;
            q[9] = 0.8f;
            q[10] = 1.2f;
            q[11] = 0.2f;
            q[12] = 0.3f;
            q[13] = 1.0f;
            q[14] = 0.0f;
            sn++;
        }
        scene[SCENE_SURF_COUNT] = (float) sn;
    }
    const char* dumpPath = std::getenv("RIME_DUMP_SCENE");
    if (dumpPath) {
        FILE* df = std::fopen(dumpPath, "wb");
        if (df) {
            std::fwrite(scene, sizeof(float), SCENE_FLOATS, df);
            std::fclose(df);
        }
    }
    std::vector<uint8_t> rgba((size_t) W * H * 4);
    if (!render_offscreen(c, scene, rgba.data())) {
        std::fprintf(stderr, "vk render failed\n");
        return 3;
    }
    FILE* f = std::fopen(outPath, "wb");
    if (!f) return 4;
    std::fprintf(f, "P6\n%d %d\n255\n", W, H);
    for (int i = 0; i < W * H; i++) {
        unsigned char rgb[3] = {rgba[i * 4], rgba[i * 4 + 1], rgba[i * 4 + 2]};
        std::fwrite(rgb, 1, 3, f);
    }
    std::fclose(f);
    destroy_all(c);
    delete c;
    std::printf("wrote %s (%dx%d)\n", outPath, W, H);
    return 0;
}
#endif
