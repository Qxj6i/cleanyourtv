package com.gathin.tvhome;
import android.view.KeyEvent;
/** Strict allow-list for commands exposed by the opt-in local remote. */
final class OneRemoteProtocol {
 private OneRemoteProtocol(){}
 static boolean authorize(String expected,String supplied){
  if(expected==null||supplied==null||expected.length()!=6||supplied.length()!=6)return false;
  return java.security.MessageDigest.isEqual(expected.getBytes(java.nio.charset.StandardCharsets.US_ASCII),supplied.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
 }
 static int keyCode(String command){if(command==null)return -1;switch(command){
  case "up":return KeyEvent.KEYCODE_DPAD_UP;case "down":return KeyEvent.KEYCODE_DPAD_DOWN;
  case "left":return KeyEvent.KEYCODE_DPAD_LEFT;case "right":return KeyEvent.KEYCODE_DPAD_RIGHT;
  case "ok":return KeyEvent.KEYCODE_DPAD_CENTER;case "back":return KeyEvent.KEYCODE_BACK;default:return -1;}}
 static float displayInches(String value){if("32.0".equals(value)||"32".equals(value))return 32f;if("55.0".equals(value)||"55".equals(value))return 55f;return Float.NaN;}
}
