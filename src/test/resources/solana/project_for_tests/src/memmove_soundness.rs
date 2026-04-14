use super::intrinsics::*;

#[no_mangle]
pub fn rule_overlapping_memmove_should_fail() {
    let first = unsafe { CVT_nondet_u8() };
    let second = unsafe { CVT_nondet_u8() };
    let third = unsafe { CVT_nondet_u8() };

    unsafe { CVT_assume(first != third) };

    let mut buf = [first, second, third, 0];

    unsafe {
        // `ptr::copy` is memmove-style: overlap is allowed and the source must be preserved.
        core::ptr::copy(buf.as_ptr(), buf.as_mut_ptr().add(1), 3);
        CVT_assert(buf[3] == first);
    }
}
