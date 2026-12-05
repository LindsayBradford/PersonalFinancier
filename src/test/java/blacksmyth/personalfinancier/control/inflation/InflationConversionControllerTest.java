/**
 * Copyright (c) 2026, Lindsay Bradford and other Contributors.
 * All rights reserved.
 *
 * This program and the accompanying materials  are made available
 * under the terms of the BSD 3-Clause licence  which accompanies
 * this distribution, and is available at
 * http://opensource.org/licenses/BSD-3-Clause
 */

package blacksmyth.personalfinancier.control.inflation;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

import org.junit.Before;
import org.junit.Test;

import blacksmyth.personalfinancier.model.Money;
import blacksmyth.personalfinancier.model.inflation.InflationConversionModel;

/**
 * The view only displays amounts to two decimal places. Committing a field without changing its 
 * displayed text must not recalculate the opposite value, or the full-precision amount is lost 
 * to the rounded one. The model amounts below are full precision that displays as 30.00. 
 */
public class InflationConversionControllerTest {

  private static final String FULL_PRECISION_AMOUNT = "30.0049";
  private static final String DISPLAYED_AMOUNT = "30.00";
  private static final String EDITED_AMOUNT = "31.00";

  private final int amountsAreEqual = 0;

  private InflationConversionModel mockModel;
  private Money initialValue;
  private Money conversionValue;

  private InflationConversionController controllerUnderTest;

  @Before
  public void testSetup() {
    mockModel = mock(InflationConversionModel.class);

    initialValue = buildMoney(FULL_PRECISION_AMOUNT);
    conversionValue = buildMoney(FULL_PRECISION_AMOUNT);

    when(mockModel.getInitialValue()).thenReturn(initialValue);
    when(mockModel.getConversionValue()).thenReturn(conversionValue);

    controllerUnderTest = new InflationConversionController(mockModel);
  }

  @Test
  public void SetInitialValue_TextIsDisplayedFormOfModelValue_ModelNotUpdated() {
    controllerUnderTest.setInitialValue(DISPLAYED_AMOUNT);

    verify(mockModel, never()).setInitialValue(any(Money.class));
    assertThat(initialValue.getTotal().compareTo(new BigDecimal(FULL_PRECISION_AMOUNT)), is(amountsAreEqual));
  }

  @Test
  public void SetInitialValue_TextDiffersFromDisplayedModelValue_ModelUpdated() {
    controllerUnderTest.setInitialValue(EDITED_AMOUNT);

    verify(mockModel).setInitialValue(initialValue);
    assertThat(initialValue.getTotal().compareTo(new BigDecimal(EDITED_AMOUNT)), is(amountsAreEqual));
  }

  @Test
  public void SetConversionValue_TextIsDisplayedFormOfModelValue_ModelNotUpdated() {
    controllerUnderTest.setConversionValue(DISPLAYED_AMOUNT);

    verify(mockModel, never()).setConversionValue(any(Money.class));
    assertThat(conversionValue.getTotal().compareTo(new BigDecimal(FULL_PRECISION_AMOUNT)), is(amountsAreEqual));
  }

  @Test
  public void SetConversionValue_TextDiffersFromDisplayedModelValue_ModelUpdated() {
    controllerUnderTest.setConversionValue(EDITED_AMOUNT);

    verify(mockModel).setConversionValue(conversionValue);
    assertThat(conversionValue.getTotal().compareTo(new BigDecimal(EDITED_AMOUNT)), is(amountsAreEqual));
  }

  private Money buildMoney(String total) {
    return new Money(Currency.getInstance("AUD"), RoundingMode.HALF_EVEN, new BigDecimal(total));
  }
}
