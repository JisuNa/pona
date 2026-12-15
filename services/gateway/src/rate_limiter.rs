use std::{
    collections::HashMap,
    net::{IpAddr, Ipv6Addr},
    sync::Mutex,
    time::{Duration, Instant},
};

const MAX_ENTRIES: usize = 10_000;
const SWEEP_INTERVAL: Duration = Duration::from_secs(1);
const IPV6_PREFIX_MASK: u128 = u128::MAX << 64;

type Hits = HashMap<IpAddr, (Instant, u32)>;

pub struct RateLimiter {
    limit: u32,
    window: Duration,
    state: Mutex<(Hits, Instant)>,
}

impl RateLimiter {
    pub fn new(limit: u32, window: Duration) -> Self {
        Self {
            limit,
            window,
            state: Mutex::new((HashMap::new(), Instant::now())),
        }
    }

    pub fn check(&self, ip: IpAddr) -> Result<(), u64> {
        self.check_at(client_key(ip), Instant::now())
    }

    fn check_at(&self, ip: IpAddr, now: Instant) -> Result<(), u64> {
        let (hits, next_sweep) = &mut *self.state.lock().unwrap();
        if hits.len() >= MAX_ENTRIES && !hits.contains_key(&ip) {
            if now >= *next_sweep {
                hits.retain(|_, (start, _)| now.duration_since(*start) < self.window);
                *next_sweep = now + SWEEP_INTERVAL;
            }
            if hits.len() >= MAX_ENTRIES {
                return Err(next_sweep.duration_since(now).as_secs() + 1);
            }
        }
        let (start, count) = hits.entry(ip).or_insert((now, 0));
        if now.duration_since(*start) >= self.window {
            (*start, *count) = (now, 0);
        }
        if *count >= self.limit {
            return Err((self.window - now.duration_since(*start)).as_secs() + 1);
        }
        *count += 1;
        Ok(())
    }
}

fn client_key(ip: IpAddr) -> IpAddr {
    match ip.to_canonical() {
        IpAddr::V6(v6) => IpAddr::V6(Ipv6Addr::from_bits(v6.to_bits() & IPV6_PREFIX_MASK)),
        v4 => v4,
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::net::{Ipv4Addr, Ipv6Addr};

    const WINDOW: Duration = Duration::from_secs(60);

    #[test]
    fn full_map_refuses_new_keys_but_keeps_existing_until_expiry() {
        let limiter = RateLimiter::new(2, WINDOW);
        let start = Instant::now();
        for index in 0..10_000u32 {
            assert!(
                limiter
                    .check_at(IpAddr::V4(Ipv4Addr::from(index)), start)
                    .is_ok()
            );
        }
        let new = IpAddr::V4(Ipv4Addr::from(10_000u32));
        assert!(limiter.check_at(new, start).is_err());
        assert!(
            limiter
                .check_at(IpAddr::V4(Ipv4Addr::from(0u32)), start)
                .is_ok()
        );
        assert!(limiter.check_at(new, start + WINDOW).is_ok());
    }

    #[test]
    fn full_map_reuses_slots_expired_between_sweeps() {
        let limiter = RateLimiter::new(2, WINDOW);
        let start = Instant::now();
        let registered = start + Duration::from_secs(10);
        for index in 0..10_000u32 {
            assert!(
                limiter
                    .check_at(IpAddr::V4(Ipv4Addr::from(index)), registered)
                    .is_ok()
            );
        }
        let existing = IpAddr::V4(Ipv4Addr::from(0u32));
        assert!(limiter.check_at(existing, start + WINDOW).is_ok());
        let new = IpAddr::V4(Ipv4Addr::from(10_000u32));
        assert!(limiter.check_at(new, registered + WINDOW).is_ok());
    }

    #[test]
    fn mapped_ipv4_and_same_ipv6_prefix_share_a_counter() {
        let limiter = RateLimiter::new(1, WINDOW);
        assert!(
            limiter
                .check(IpAddr::V4(Ipv4Addr::new(10, 0, 0, 1)))
                .is_ok()
        );
        assert!(
            limiter
                .check(IpAddr::V6(Ipv4Addr::new(10, 0, 0, 1).to_ipv6_mapped()))
                .is_err()
        );
        assert!(
            limiter
                .check(IpAddr::V6(Ipv6Addr::new(0x2001, 0xdb8, 0, 1, 0, 0, 0, 1)))
                .is_ok()
        );
        assert!(
            limiter
                .check(IpAddr::V6(Ipv6Addr::new(0x2001, 0xdb8, 0, 1, 9, 9, 9, 9)))
                .is_err()
        );
        assert!(
            limiter
                .check(IpAddr::V6(Ipv6Addr::new(0x2001, 0xdb8, 0, 2, 0, 0, 0, 1)))
                .is_ok()
        );
    }
}
