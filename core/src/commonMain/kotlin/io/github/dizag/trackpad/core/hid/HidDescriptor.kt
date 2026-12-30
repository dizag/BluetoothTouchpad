package io.github.dizag.trackpad.core.hid

/**
 * The HID report descriptor: a mouse (report [MOUSE_ID]) and a keyboard (report [KEYBOARD_ID]).
 * Each line below is one descriptor item.
 */
object HidDescriptor {
    const val MOUSE_ID = 1
    const val KEYBOARD_ID = 2

    /** Scroll units in one wheel notch once the computer enables the Resolution Multiplier. */
    const val WHEEL_UNITS = 120

    /** Wheel units to an inch, as the descriptor declares it: macOS takes a wheel without one for 9. */
    const val WHEEL_RESOLUTION = 1270

    /** [fineScroll] offers the computer a Resolution Multiplier for each scroll axis. */
    fun build(fineScroll: Boolean): ByteArray = mouse(fineScroll) + keyboard()

    private fun mouse(fineScroll: Boolean): ByteArray = items(
        0x05, 0x01, // Usage Page (Generic Desktop)
        0x09, 0x02, // Usage (Mouse)
        0xA1, 0x01, // Collection (Application)
        0x85, MOUSE_ID,
        0x09, 0x01, //   Usage (Pointer)
        0xA1, 0x00, //   Collection (Physical)
        0x05, 0x09, //     Usage Page (Button)
        0x19, 0x01, //     Usage Minimum (1)
        0x29, 0x03, //     Usage Maximum (3)
        0x15, 0x00, //     Logical Minimum (0)
        0x25, 0x01, //     Logical Maximum (1)
        0x75, 0x01, //     Report Size (1)
        0x95, 0x03, //     Report Count (3)
        0x81, 0x02, //     Input (Data, Variable, Absolute)
        0x75, 0x05, //     Report Size (5)
        0x95, 0x01, //     Report Count (1)
        0x81, 0x03, //     Input (Constant)
        0x05, 0x01, //     Usage Page (Generic Desktop)
        0x09, 0x30, //     Usage (X)
        0x09, 0x31, //     Usage (Y)
        0x16, 0x01, 0x80, // Logical Minimum (-32767)
        0x26, 0xFF, 0x7F, // Logical Maximum (32767)
        0x75, 0x10, //     Report Size (16)
        0x95, 0x02, //     Report Count (2)
        0x81, 0x06, //     Input (Data, Variable, Relative)
    ) + scroll(fineScroll) + items(
        0xC0, //         End Collection
        0xC0, //       End Collection
    )

    private fun scroll(fineScroll: Boolean): ByteArray {
        val wheel = items(
            0x05, 0x01, //       Usage Page (Generic Desktop)
            0x09, 0x38, //       Usage (Wheel)
        ) + scrollInput()
        val pan = items(
            0x05, 0x0C, //       Usage Page (Consumer)
            0x0A, 0x38, 0x02, // Usage (AC Pan)
        ) + scrollInput()
        if (!fineScroll) return wheel + pan

        val featurePadding = items(
            0x75, 0x04, //       Report Size (4)
            0x95, 0x01, //       Report Count (1)
            0xB1, 0x03, //       Feature (Constant)
        )
        return withMultiplier(wheel) + withMultiplier(pan) + featurePadding
    }

    private fun scrollInput(): ByteArray = items(
        0x15, 0x81, //       Logical Minimum (-127)
        0x25, 0x7F, //       Logical Maximum (127)
        0x35, 0xFF, //       Physical Minimum (-1)
        0x45, 0x01, //       Physical Maximum (1)
        0x55, 0x0F, //       Unit Exponent (-1): 254 units in 0.2, WHEEL_RESOLUTION
        0x75, 0x08, //       Report Size (8)
        0x95, 0x01, //       Report Count (1)
        0x81, 0x06, //       Input (Data, Variable, Relative)
        0x35, 0x00, //       Physical Minimum (0): back to "same as logical"
        0x45, 0x00, //       Physical Maximum (0)
        0x55, 0x00, //       Unit Exponent (0)
    )

    /** A multiplier affects only the axes in its own logical collection. */
    private fun withMultiplier(axis: ByteArray): ByteArray = items(
        0xA1, 0x02, //     Collection (Logical)
        0x05, 0x01, //       Usage Page (Generic Desktop)
        0x09, 0x48, //       Usage (Resolution Multiplier)
        0x15, 0x00, //       Logical Minimum (0)
        0x25, 0x01, //       Logical Maximum (1)
        0x35, 0x01, //       Physical Minimum (1)
        0x45, WHEEL_UNITS, // Physical Maximum
        0x75, 0x02, //       Report Size (2)
        0x95, 0x01, //       Report Count (1)
        0xB1, 0x02, //       Feature (Data, Variable, Absolute)
        0x35, 0x00, //       Physical Minimum (0): back to "same as logical"
        0x45, 0x00, //       Physical Maximum (0)
    ) + axis + items(
        0xC0, //           End Collection
    )

    private fun keyboard(): ByteArray = items(
        0x05, 0x01, // Usage Page (Generic Desktop)
        0x09, 0x06, // Usage (Keyboard)
        0xA1, 0x01, // Collection (Application)
        0x85, KEYBOARD_ID,
        0x05, 0x07, //   Usage Page (Keyboard)
        0x19, 0xE0, //   Usage Minimum (Left Control)
        0x29, 0xE7, //   Usage Maximum (Right GUI)
        0x15, 0x00, //   Logical Minimum (0)
        0x25, 0x01, //   Logical Maximum (1)
        0x75, 0x01, //   Report Size (1)
        0x95, 0x08, //   Report Count (8)
        0x81, 0x02, //   Input (Data, Variable, Absolute)
        0x75, 0x08, //   Report Size (8)
        0x95, 0x01, //   Report Count (1)
        0x81, 0x03, //   Input (Constant): reserved byte
        0x05, 0x08, //   Usage Page (LED)
        0x19, 0x01, //   Usage Minimum (Num Lock)
        0x29, 0x05, //   Usage Maximum (Kana)
        0x75, 0x01, //   Report Size (1)
        0x95, 0x05, //   Report Count (5)
        0x91, 0x02, //   Output (Data, Variable, Absolute)
        0x75, 0x03, //   Report Size (3)
        0x95, 0x01, //   Report Count (1)
        0x91, 0x03, //   Output (Constant)
        0x05, 0x07, //   Usage Page (Keyboard)
        0x19, 0x00, //   Usage Minimum (0)
        0x29, 0x65, //   Usage Maximum (101)
        0x15, 0x00, //   Logical Minimum (0)
        0x25, 0x65, //   Logical Maximum (101)
        0x75, 0x08, //   Report Size (8)
        0x95, 0x06, //   Report Count (6)
        0x81, 0x00, //   Input (Data, Array)
        0xC0, //       End Collection
    )

    private fun items(vararg bytes: Int) = ByteArray(bytes.size) { bytes[it].toByte() }
}
