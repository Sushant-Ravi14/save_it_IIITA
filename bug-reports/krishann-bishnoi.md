The glitch in setting limits

as you might know there is a cap in the amount of money this app can handle and that is 9223372036854775807 now this itself is a bug but taking this as a feature to prevent overloading of app and prooving in more glitches... so now the problem i found was that, while being in the settings and changing the monthly weekly limits, if we put up a larger number than the number provided, it brings us back to the original number, but what happens is that sometimes the larger number persists even when clicked on the Save button, and if we change the number (add one more element to increase it) and click save, it have a possibility of working, and also a possibility of still not working... 

to reproduce this, go to settings and go to any cap, lets say monthly cap, and we type a large number... larger than 9223372036854775807 and press save, and now it would lead to the number 9223372036854775807 and now add a random number and spam save, if it goes back to 9223372036854775807 then again add the number and spam save... u will get one case in which even when u are pressing save u are not going back to 9223372036854775807...

expected behaviour should be that it should lead to 9223372036854775807 every time, but it glitches sometimes

actual behaviour - but it glitches sometimes

impact being - not a very big impact but this glitch can be fixed easily

possible root cause - the spamming of save might be causing this effect

solution - i would like to suggest a solution for this, that is, instead of changing the number on clicking save, we dont even let the user type past the value 9223372036854775807... like example he starts typing one zero zero zero so on, he reaches 1000000000000000000 now if he adds next zero he will go past our cap value, so there are 2 options now, that we hold the user on 1000000000000000000 only on click of another 0 or we make the value 9223372036854775807 

Android version: 17
Version: A176BXXU8DZJ5

will attach proof in a screen recording