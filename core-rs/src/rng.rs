/// 精确复刻 java.util.Random（48 位 LCG），保证移植后的关卡、发球与粒子随机序列与 Java 版一致。
#[derive(Clone, Copy)]
pub struct JavaRng {
    seed: u64,
}

const MULT: u64 = 0x5DEECE66D;
const ADD: u64 = 0xB;
const MASK: u64 = (1u64 << 48) - 1;

impl JavaRng {
    pub fn new(seed: i64) -> Self {
        Self { seed: ((seed as u64) ^ MULT) & MASK }
    }

    pub fn next(&mut self, bits: u32) -> i32 {
        self.seed = (self.seed.wrapping_mul(MULT).wrapping_add(ADD)) & MASK;
        (self.seed >> (48 - bits)) as i32
    }

    pub fn next_int(&mut self, bound: i32) -> i32 {
        if bound <= 0 {
            return 0;
        }
        let m = bound - 1;
        if (bound & m) == 0 {
            return (((bound as i64) * (self.next(31) as i64)) >> 31) as i32;
        }
        let mut u = self.next(31);
        let mut r = u % bound;
        while u.wrapping_sub(r).wrapping_add(m) < 0 {
            u = self.next(31);
            r = u % bound;
        }
        r
    }

    pub fn next_float(&mut self) -> f32 {
        (self.next(24) as f32) / ((1u32 << 24) as f32)
    }

    pub fn next_boolean(&mut self) -> bool {
        self.next(1) != 0
    }

    pub fn next_double(&mut self) -> f64 {
        (((self.next(26) as u64) << 27) + (self.next(27) as u64)) as f64 / ((1u64 << 53) as f64)
    }
}
