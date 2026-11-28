package stackabletools

import net.minecraft.test.TestContext
import net.minecraft.text.Text

// 1.21.5 only exposes the Text overload; later versions also accept String.
internal fun TestContext.throwGameTestException(message: String) {
    throwGameTestException(Text.literal(message))
}
