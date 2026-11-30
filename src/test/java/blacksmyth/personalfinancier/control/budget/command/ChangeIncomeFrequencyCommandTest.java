/**
 * Copyright (c) 2026, Lindsay Bradford and other Contributors.
 * All rights reserved.
 *
 * This program and the accompanying materials  are made available
 * under the terms of the BSD 3-Clause licence  which accompanies
 * this distribution, and is available at
 * http://opensource.org/licenses/BSD-3-Clause
 */

package blacksmyth.personalfinancier.control.budget.command;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;

import org.junit.Before;
import org.junit.Test;

import blacksmyth.personalfinancier.model.CashFlowFrequency;
import blacksmyth.personalfinancier.model.budget.BudgetItem;
import blacksmyth.personalfinancier.model.budget.BudgetModel;

/**
 * The model mock only knows about income items (expense items are left unstubbed, so empty),
 * so any lookup of an income item in the expense items fails these tests.
 */
public class ChangeIncomeFrequencyCommandTest {

  private BudgetModel mockModel;

  @Before
  public void testSetup() {
    mockModel = mock(BudgetModel.class);

    ArrayList<BudgetItem> items = new ArrayList<BudgetItem>(
        Arrays.asList(
            mockItem("Wages", CashFlowFrequency.Daily),
            mockItem("Bonus", CashFlowFrequency.Daily),
            mockItem("Interest", CashFlowFrequency.Daily)
        )
    );
    when(mockModel.getIncomeItems()).thenReturn(items);
  }

  @Test
  public void DoCmd_ValidIncomeItemIndex_SetsFrequencyOnModelForThatIndex() {
    ChangeIncomeFrequencyCommand.doCmd(mockModel, 2, CashFlowFrequency.Weekly);

    verify(mockModel).setIncomeItemFrequency(2, CashFlowFrequency.Weekly);
  }

  @Test
  public void PresentationNames_AfterDoCmd_NameTheIncomeItemAndItsFrequencies() {
    ChangeIncomeFrequencyCommand command =
        ChangeIncomeFrequencyCommand.doCmd(mockModel, 0, CashFlowFrequency.Weekly);

    assertThat(command.getUndoPresentationName(), containsString("Wages"));
    assertThat(command.getUndoPresentationName(), containsString("Daily"));
    assertThat(command.getRedoPresentationName(), containsString("Wages"));
    assertThat(command.getRedoPresentationName(), containsString("Weekly"));
  }

  private BudgetItem mockItem(String description, CashFlowFrequency frequency) {
    BudgetItem mockItem = mock(BudgetItem.class);
    when(mockItem.getDescription()).thenReturn(description);
    when(mockItem.getFrequency()).thenReturn(frequency);
    return mockItem;
  }
}
