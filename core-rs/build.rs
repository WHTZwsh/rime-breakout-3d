use std::env;
use std::path::{Path, PathBuf};
use std::process::Command;

fn main() {
    println!("cargo:rerun-if-changed=csrc/shim.c");
    println!("cargo:rerun-if-changed=build.rs");

    let target = env::var("TARGET").unwrap_or_default();
    let out_dir = PathBuf::from(env::var("OUT_DIR").unwrap());
    let src = Path::new("csrc/shim.c");
    let obj = out_dir.join("shim.o");
    let lib = out_dir.join("libshim.a");

    let is_android = target.contains("android");
    let (cc_bin, mut cc_args): (String, Vec<String>) = if is_android {
        let ndk = env::var("ANDROID_NDK_HOME")
            .unwrap_or_else(|_| "/root/android-sdk/ndk/26.3.11579264".to_string());
        let prebuilt = format!("{}/toolchains/llvm/prebuilt/linux-x86_64", ndk);
        let triple = if target.starts_with("aarch64") {
            "aarch64-linux-android"
        } else {
            "x86_64-linux-android"
        };
        (format!("{}/bin/{}24-clang", prebuilt, triple), Vec::new())
    } else {
        let javahome = env::var("JAVA_HOME")
            .unwrap_or_else(|_| "/root/.sdkman/candidates/java/current".to_string());
        (
            "cc".to_string(),
            vec![
                format!("-I{}/include", javahome),
                format!("-I{}/include/linux", javahome),
            ],
        )
    };

    let mut cmd = Command::new(&cc_bin);
    cmd.args(&cc_args)
        .arg("-O2")
        .arg("-fPIC")
        .arg("-c")
        .arg(src)
        .arg("-o")
        .arg(&obj);
    if !is_android {
        cmd.env("LC_ALL", "C");
    }
    let status = cmd.status().expect("failed to run C compiler for shim.c");
    if !status.success() {
        panic!("shim.c compile failed with {}", status);
    }

    let ar_bin = if is_android {
        let ndk = env::var("ANDROID_NDK_HOME")
            .unwrap_or_else(|_| "/root/android-sdk/ndk/26.3.11579264".to_string());
        format!("{}/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-ar", ndk)
    } else {
        "ar".to_string()
    };
    let st = Command::new(ar_bin)
        .arg("crs")
        .arg(&lib)
        .arg(&obj)
        .status()
        .expect("failed to run ar");
    assert!(st.success(), "ar failed");

    println!("cargo:rustc-link-search=native={}", out_dir.display());
    println!("cargo:rustc-link-lib=static=shim");
    println!("cargo:rustc-link-arg=-Wl,--exclude-libs,ALL");
    let _ = &mut cc_args;
}
