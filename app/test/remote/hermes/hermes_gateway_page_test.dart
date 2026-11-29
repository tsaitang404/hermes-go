import 'package:dsh_app/app.dart';
import 'package:dsh_app/l10n/l10n.dart';
import 'package:dsh_app/ui/hermes/hermes_gateway_page.dart';
import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart' as material_ui show GlobalMaterialLocalizations;
import 'package:shared_preferences/shared_preferences.dart';

void main() {
  testWidgets('Gateway page renders with MaterialLocalizations under the app root', (tester) async {
    SharedPreferences.setMockInitialValues({});
    await tester.pumpWidget(const ProviderScope(child: DshApp(home: HermesGatewayPage())));
    await tester.pump();

    expect(tester.takeException(), isNull);
    expect(find.text('Hermes Gateway'), findsOneWidget);
  });

  testWidgets('Gateway direct form validates safely and can switch back to SSH', (tester) async {
    SharedPreferences.setMockInitialValues({});
    await tester.pumpWidget(
      const ProviderScope(
        child: MaterialApp(
          locale: AppLocale.zhCN,
          localizationsDelegates: [
            L10n.delegate,
            ...GlobalMaterialLocalizations.delegates,
            ...material_ui.GlobalMaterialLocalizations.delegates,
          ],
          supportedLocales: AppLocale.supported,
          home: HermesGatewayPage(),
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(tester.takeException(), isNull);
    expect(find.text('Hermes Gateway'), findsOneWidget);
    expect(find.text('网关直连'), findsOneWidget);
    expect(find.text('网关 URL'), findsOneWidget);
    expect(find.text('网关密码'), findsOneWidget);

    await tester.tap(find.text('连接'));
    await tester.pumpAndSettle();
    expect(find.text('请输入有效的网关 URL。'), findsOneWidget);

    await tester.tap(find.text('网关直连'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('SSH 隧道').last);
    await tester.pumpAndSettle();

    expect(tester.takeException(), isNull);
    expect(find.text('通过已保存的 SSH 主机'), findsOneWidget);
    expect(find.text('网关 URL'), findsNothing);

    await tester.pumpWidget(
      const ProviderScope(
        child: MaterialApp(
          locale: AppLocale.en,
          localizationsDelegates: [
            L10n.delegate,
            ...GlobalMaterialLocalizations.delegates,
            ...material_ui.GlobalMaterialLocalizations.delegates,
          ],
          supportedLocales: AppLocale.supported,
          home: HermesGatewayPage(),
        ),
      ),
    );
    await tester.pumpAndSettle();
    await tester.tap(find.text('SSH tunnel'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Direct gateway').last);
    await tester.pumpAndSettle();
    expect(find.text('Direct gateway'), findsOneWidget);
    expect(find.text('Gateway URL'), findsOneWidget);
    expect(find.text('Gateway password'), findsOneWidget);
    expect(tester.takeException(), isNull);
  });
}
