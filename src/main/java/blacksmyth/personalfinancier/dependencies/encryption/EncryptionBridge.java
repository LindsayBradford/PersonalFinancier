/**
 * Copyright (c) 2012, Lindsay Bradford and other Contributors.
 * All rights reserved.
 * 
 * This program and the accompanying materials  are made available 
 * under the terms of the BSD 3-Clause licence  which accompanies 
 * this distribution, and is available at
 * http://opensource.org/licenses/BSD-3-Clause
 */

package blacksmyth.personalfinancier.dependencies.encryption;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * A class implementing the 'refined abstraction class' of the Bridge pattern, allowing a bridge 
 * of all needed functionality between the application and the AES-256 encryption supplied by the JDK.
 */

public final class EncryptionBridge implements IEncryptionBridge {
  
  private static final Logger LOG = LogManager.getLogger(EncryptionBridge.class);
  
  @Override
  public String encrypt(char[] password, String content) {
      return getConcreteBridge().encrypt(password, content);
  }

  @Override
  public String decrypt(char[] password, String content) {
      return getConcreteBridge().decrypt(password, content);
  }
  
  @Override
  public byte[] encrypt(char[] password, byte[] content) {
      return getConcreteBridge().encrypt(password, content);
  }

  @Override
  public byte[] decrypt(char[] password, byte[] content) {
      return getConcreteBridge().decrypt(password, content);
  }
  
  private IEncryptionBridge getConcreteBridge() {
    LOG.info("Found encryption bridge [{}]", JdkEncryptionBridge.getInstance().getName());
    return JdkEncryptionBridge.getInstance();
  }
}
