package com.gathin.tvhome;
import org.junit.Test;import static org.junit.Assert.*;
public class OneRemoteProtocolTest {
 @Test public void rejectsMissingPin(){assertFalse(OneRemoteProtocol.authorize("482915",null));assertFalse(OneRemoteProtocol.authorize("482915",""));}
 @Test public void rejectsIncorrectPin(){assertFalse(OneRemoteProtocol.authorize("482915","482914"));assertFalse(OneRemoteProtocol.authorize("482915","4829150"));}
 @Test public void acceptsCorrectPin(){assertTrue(OneRemoteProtocol.authorize("482915","482915"));}
 @Test public void acceptsOnlyNavigationAllowlist(){for(String k:new String[]{"up","down","left","right","ok","back"})assertTrue(OneRemoteProtocol.keyCode(k)>=0);assertEquals(-1,OneRemoteProtocol.keyCode("shell"));assertEquals(-1,OneRemoteProtocol.keyCode("../"));}
 @Test public void acceptsOnlyDisplayPresets(){assertEquals(32f,OneRemoteProtocol.displayInches("32.0"),.001f);assertEquals(55f,OneRemoteProtocol.displayInches("55.0"),.001f);assertTrue(Float.isNaN(OneRemoteProtocol.displayInches("43.0")));}
}