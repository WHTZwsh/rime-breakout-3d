use crate::types::Brick;

pub struct HookCtx<'a> {
    pub num: &'a mut [f32; 3],
    pub score: &'a mut i32,
    pub lives: &'a mut i32,
    pub level: &'a mut i32,
    pub state: &'a mut i32,
    pub paddle_x: &'a mut f32,
    pub bricks: &'a mut Vec<Brick>,
    pub deferred_load: &'a mut Option<i32>,
}

pub trait HookBridge {
    fn active(&self) -> bool;
    fn has_hook(&self, name: &str) -> bool;
    fn dispatch(&mut self, name: &str, a: f64, b: f64, c: f64, ctx: &mut HookCtx<'_>) -> bool;
    fn output(&mut self, key: &str) -> Option<String>;
}

pub struct NullHooks;

impl HookBridge for NullHooks {
    fn active(&self) -> bool { false }
    fn has_hook(&self, _name: &str) -> bool { false }
    fn dispatch(&mut self, _name: &str, _a: f64, _b: f64, _c: f64, _ctx: &mut HookCtx<'_>) -> bool { false }
    fn output(&mut self, _key: &str) -> Option<String> { None }
}
