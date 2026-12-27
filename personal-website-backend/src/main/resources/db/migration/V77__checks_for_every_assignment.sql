-- What each assignment's code is run with, so an answer can be compared with the model solution. No accounts, no answers.
-- A question is found by its id, or by its title and text (hashed) where the id is another one. One that isn't on a server is skipped.
-- Written answers, and tasks where the student picks the values or the words, have none: they are reviewed by hand.
WITH questions (number, id, hash) AS (VALUES
    (1, '2409a988-f6e1-4da9-887c-66fb29eb6c44'::uuid, 'f695918cd1262affbb9d09faa08a9287'),
    (2, 'bf67c398-e3cb-4571-b80a-7b38f68dbe88', 'a19a64732f43f5b0e65509c1dd5eca16'),
    (3, '319d1a28-624b-484c-83df-6ad75ab85477', 'a7367b0bb32972cc654958d8046eba52'),
    (4, 'a1b906bc-50f0-490c-bc82-4579e0791623', 'e5b03d588d22a0f55e2512e4369f6b59'),
    (5, '2f561342-ce0f-4d97-a0a8-1e269c7c47c4', 'd7ac418e9076ab46634dabb891a1a3fb'),
    (6, '3c694133-a50c-41d5-9fc2-6e716ac9fe6b', 'a230d875f8fd8729d442d248f374ec96'),
    (7, '7e96d992-6714-4fb6-bc4c-15c5c50d2ba4', 'e4e0db037ee70ac3f985b86111d66a62'),
    (7, 'd9073533-4dbf-4f11-ab25-2aab11c3c38f', 'e459dd1b52b5c07130a0e7b9dafa074f'),
    (7, '2e944a6d-7dd5-48fb-b7a8-355e578abcb5', '35b5593116a4c744494771ff4c8c88d4'),
    (7, 'a8789a17-c814-4e16-b81b-f526c1c57543', '8051b60ae320c2ecb6951486dcfab213'),
    (7, 'ac16ab8b-3adf-4382-89b0-2c465eaa2dc6', '7cc4c4c099b48f46699932a7a79f1c20'),
    (7, '7c4d6ecd-f986-4e57-be8f-8470e3f34dec', 'a65b9b31a15300a9ac6bb0e3aa1f4026'),
    (7, '6d9ce06b-00fc-4990-86b9-01e86e291784', '03c4c414eacb1704643f278c60678a1d'),
    (7, 'cd6d8b79-e470-4635-bcd1-c5849c834019', 'bda3225421716834f4be8ca166dea269'),
    (7, '0d0d8ddd-7a40-4638-b50b-2233a8a61c00', 'ae25a32b39f37aca7c2c13cdec6cfe5e'),
    (7, 'fe8eba2b-3a8f-4f2f-b17e-7c61bac1f266', '2eecee2d46ebccb8a33ea5244e5159ee'),
    (7, '5a5453de-5eab-4946-84d0-531d3cfe131b', 'baa1308e28c2ef48097abcfd7a49b314'),
    (7, 'c40d1b71-cdd4-4c72-9d59-d7834dd004bd', 'e4e3c8537cf27c7d6157e0c29c92100c'),
    (7, 'eed304f0-97b6-4799-99e3-c60510046736', 'd3dc86b018d9143df216274a7bfddb5b'),
    (7, 'f40fe6f5-206e-4ef2-9b98-5324a0b1200b', '5a7b69c86cd26f03c1f1ebbb40cc857d'),
    (7, '3071a2ee-868a-4d72-8dc4-1b0115e8ecbb', '81f193c708a598aac2c850435a5bbb31'),
    (7, '27a5b47f-bc44-4b22-bb9f-c46ecb04c33a', '04ae5a9262b029ea59ba5c9c7b35e4c3'),
    (7, '265706cc-3be5-41e5-b3ee-33d430e8d890', '04ae5a9262b029ea59ba5c9c7b35e4c3'),
    (8, 'cd7b974e-a21d-49c5-8357-e459348c9f35', '2d89892ad85b41254f565cfb453c9161'),
    (9, '227073dc-eb11-474f-b7b3-35f1cdbaf1f4', 'adba7d1170e1cb4e73543739bbb479bc'),
    (10, 'ea62a2a5-1b05-472f-80b7-ee7139e1075e', 'd677bb08a3240a27c4eefbec4b016d82'),
    (11, 'fe6ac4ff-e418-47f4-b266-e69ed31703f5', '34fc465a7726d2243767065334e1802b'),
    (12, '899894f5-2858-41d9-9d32-c87ad7c35704', '694d9137896d60c65c5e92b8525e8dec'),
    (13, 'c75ce96f-f533-4a46-8c29-34eb2d16e124', '3f5ecb8650394a7108bec45b3701e0a6'),
    (14, 'a51d553e-150d-497e-b4d8-af092811edf5', '969866f735391c029091de3e81ab9e91'),
    (15, '699a5038-68e0-4fa7-b1fa-68c431d292af', '8a182018facdf9fa64f56e8d394059bd'),
    (15, '21543d01-cd5b-4744-b00f-dad6ec19aa1e', '938f31089ac5a3cc5ea396b2d619dd08'),
    (16, '55f0160d-0f10-42ea-883f-b31495792875', '0eb1a980acf5f5d74b62f864e4710c99'),
    (17, '5b20fed0-374c-4828-bae7-1cfa204dff2d', '132b480c4cf861347faf63344951c1b8'),
    (18, '254854fc-aad2-46eb-aee7-caa362691246', 'dae3a96633e967142d27c3596f09219d'),
    (19, 'ea5b2607-6df0-4b48-9847-31876ae6312b', '88fc612df7add3b31418ae513abb3214'),
    (20, 'c1f432e3-1eb2-456b-8b32-6a5f1616db50', '3790efe01300d0f64d89c4ec41577611'),
    (21, 'f9608620-66db-4b34-856b-0eaea0b08dc5', '8df9da12093784966625c9bd402040a6'),
    (22, '2c83e392-18e7-47db-a87a-0d232b158d53', '79f8f151b8cffc3d37960f395c5f592c'),
    (23, '2cc2ba63-3740-42c0-97cb-d2853dd8ef92', '013b699e099e74f39645366a0d660366'),
    (24, '89e4b237-cfeb-42c9-a0cf-387273854e6b', '8b63481e2681ab55d6a6d8d53f5b667c'),
    (25, 'd89f0841-64ca-4862-aef3-3545f105068c', 'bc3f8ef982bd0f172dca45d69543949f'),
    (26, '4a25cc69-2f9f-4685-82cc-b0938c42d643', '5d6a54ccaf4aeb7d918fe6e060b9e266'),
    (27, '9ccc7099-645c-4c04-9a9b-fb4f68c9ad79', 'dfb8eb0abcb846b04788ea8ae775dadb'),
    (28, 'fdd64cea-9aad-49a3-a7d9-3338c701b05d', '6cc6c1bd1107d4cbd02d1d7342f52d56'),
    (29, 'e5e82340-14c4-4e3e-8a2f-aa0966d6a59f', '2739783d617b538b88d33df8ce407cfd'),
    (30, '96a3053d-9913-46b8-9269-a6ce8bfccc3f', '05091aaa900f94ee0886e0e2bb28764e'),
    (31, 'faa8df4f-9aaf-4984-96b8-76fc240f57cf', '32007d2b3d1152d32f0d3c862e3dbfef'),
    (32, 'c8074438-e6fa-4ef0-bb37-d8d03f770644', '04c6ef6dac128b52e0c2992f8b4adb36'),
    (33, 'a525a11e-5a39-4884-9d87-2d15aa9c482d', '77d6fad1757fb0deddff74041c5b39eb'),
    (34, '7b369112-4d7e-403e-8f1a-c681fd9dda0a', '4b0f7a80c8cb3f62235d81545108150a'),
    (35, '48fddb31-9497-4488-b1a7-eb3124124a94', '7ffd2f5017be735a7b07eec672d012e5'),
    (36, '9e8ab944-de62-462a-ac9d-9ec3af16a40c', 'd6f7edd7fa9ac217dc1ac5da01e9c616'),
    (37, '22448eb5-1ac2-4f12-bc47-468bc3b62c27', '63b8613c4f4302841996ac6aaa19a1ff'),
    (38, '879c0f34-bac1-47d0-abf6-98b29b1d0174', '8a453e15ff9fb6c882ab49e50ddce9dd'),
    (39, 'd47dc45a-d002-42ba-bed2-28d3b1c89a25', 'b51487f1d9c3dfefbaf2692dcc9b30b1'),
    (40, '9cea38e6-60a1-4fc5-863c-659eec268432', '2e949b1e28ce649b0755ac8812b19c3b'),
    (41, 'b9d07153-2160-4559-b577-59fe78605f76', 'fdbe5ef3f07c9e9454245c7352e5010c'),
    (42, '6e9b6252-44e3-44ac-bb51-b1f09a9f7329', '0811c8ce63966a4af6380e1847953b21'),
    (43, 'c4d6938f-0726-4a58-82c6-8db2cb3a3c8e', '95a65e576d1b835230c58c8317b39b35'),
    (44, 'c3785fdd-657a-468c-b41f-f82a77ffd6f7', '58f6c756bdb97793ce740fc27af2e6dc'),
    (45, '4b8b6570-02fd-45d1-a2dc-4f261d881884', '1999bfdfa1cc2cd229dace8c44e57955'),
    (46, '3bb89506-1534-449e-b47f-f1b3f00cb13d', '3177555e9b45c5bd34109dc8c7de183c'),
    (47, '42d5c122-c617-4217-afa3-4128a4f96b86', '1e4f69f9cea6b875642b58d04e25b904'),
    (48, '13df76c5-30c6-4bea-a12b-62ec8e7f9554', 'f36a89f366dfb0bd170dde5e8074b774'),
    (49, 'b2c8a76b-2ec0-4912-bbfc-8d1932598ee0', '118c75228394402ed5a26a02eded7431'),
    (50, 'cf3580f1-0f76-44bb-965b-f470d8dcfd0c', '9ac1b9e88a31a032835afc2a60fe64d7'),
    (51, '9a27a23a-0b44-4b27-bc42-26d1d6989e6a', '79040e6ab7f088907f79c0fdd74bdf09'),
    (52, 'b20b7f15-a155-49a2-99b5-08c2ce6af662', '901f0e2f9707ba159752fe6f3438a7cf'),
    (53, 'eda66c6b-4662-4794-9e86-e1b37a0240e0', '30b1d95769c32769c36c66a9c62c140a'),
    (54, '225c31e5-ef17-4a92-bbff-7467258cf83e', 'f8f734f741a9afa925af3179ff815354'),
    (55, 'f980110d-e5ee-47f6-976f-960e6a0aaad0', 'ca58adfd6590b3225ac0c9e45814283a'),
    (56, 'be391e4c-0a52-4556-a51b-63c2b581a931', '5f6dfe2dcf6beaed2b15e81cb8b5af85'),
    (57, '4115e5b8-bd26-4819-a8f4-b8619317f16e', 'aa3be8025868a9c001c89f0fe8c10485'),
    (58, '62002bdb-b75e-4991-a4e2-f2e8701cee7e', '16fa2adc068359f04064296bdc1e16b3'),
    (59, '03457808-df4d-41e8-92f0-87729ae614b2', '050fce2e32a2aed95b1d6031e59cafb9'),
    (60, '07c6f93e-54ff-42bb-be61-df5280db6947', '875e1ed4ad1cb45fdf942e63f4723f37'),
    (61, '0b34bee5-9bd5-4d24-8f2e-e83aa3d00cc5', 'f5d9d03465df6e1036b935da4abc6e2e'),
    (62, '1b390a66-3958-404c-8565-1bca678171e1', 'd5ec94a9f53bd351cf1280a84e387d2f'),
    (63, '4c65cfb3-0282-4da6-95df-ad8dd0386609', '3a9e345657c856e74746b1bbc2b0891e'),
    (64, '7206b483-548d-4e13-b48c-1386045a4be2', '26a42ab771c603cdf9790921206b817d'),
    (65, '898bf833-9077-4644-870f-16958f4892bd', '91a034338283a0cce12e84bc9acb4f39'),
    (66, '19ca93c1-648c-4d22-bee3-375035efcb60', 'be7c86c544d53dfb4cabb05b254b7bdf'),
    (67, 'e03be83c-6cb5-4ff1-87c6-80620968151d', '742c3e1643c7bbe16983f6ea22d7699b'),
    (68, '0c40c88f-a351-47dc-811b-455973c929eb', '2c3ca72081f48b29b806b72ad45005e8'),
    (69, '2e96aecd-086d-4377-8c6c-e22b8e2019d3', '8e908841c90e01a2607cb234af8bc6c6'),
    (70, '2ce86544-b30d-4591-a7cb-348381496bc6', 'dd49886382ea82bd82894f0f04449dda'),
    (71, '8aef427a-63a2-49f0-8e93-9be1fbd89b9b', '64eb4c725caae46d15406b9187be1abc'),
    (72, 'fe5f8dce-ff0d-4a60-a657-30e6abb4421d', '77627b505cba6d5b98761f09ba11b118'),
    (73, 'b613921c-0f30-43b7-b254-83feb220c7d2', '49dc1babdaa02bd795fdba2493635a14'),
    (74, '618d4704-c74f-43e5-ac21-6aed1e9a0e78', 'c78a7b2c02e28f72a7f1a41e4aaf04bb'),
    (75, '907dfb7b-c6c6-43ba-8672-84f8d4ccb0bb', 'eff1e01c7287a8e6c054eaec225d25d8'),
    (76, '3fd17dee-dd02-41a6-8740-881105371de4', 'a9ee39dde9fded8cbd66a30aa0a3ec85'),
    (77, '3c21b17e-def1-4cbc-a07e-922c1cd7c75b', 'dc2ffcbeff3d2b35d55a1aad7d6bd808'),
    (78, '2acdc290-6505-41b1-919a-732bf755e7ce', 'b06650735f296a9c17385ea5454e5ff2'),
    (79, 'd769df3f-27a7-47eb-9089-fdc44b7dbc74', 'b2a2aa256970588d82fc786ad2fd8f6e'),
    (80, 'a639fc04-77bf-484a-bf19-bf2079238fd5', '8425f6653cf930faf7425de40d9d762e'),
    (81, '18dbd0ca-dcc2-48b6-9d96-ae71c5fe0f40', '187c2137079c1acfb930d33f36db59d8'),
    (82, '63c29ad7-802c-4a54-8180-c39b78934796', '1fa014fd2e47f07c208e1dcacdc00194'),
    (83, '38ce43ae-95f3-4ca6-8f58-08f8abebc561', '28e66c68e978d32a8a1dacfbce57949d'),
    (84, 'ebe77467-65df-4329-b75e-c799519dfa07', 'f6a5129d8623d78e8b7d1c4b6c42ea21'),
    (85, '41ad6f22-3076-45ee-8c7d-679d2492edaa', '8901042d2eb811d5f0d810e1c63ea40c'),
    (86, 'cc60f028-7e4d-4764-b7d7-06f9a6a62b2a', '7e245ef26b4ada1563787e1ac55a29eb'),
    (87, 'c86ba650-0960-4950-bce1-591d20c24a8b', '7fec0f613b3ac42559b69690acb1be54'),
    (88, '6eea7abd-aa88-4001-a5ec-05f69d6722b9', '08fd4a6cba2d84b7f5b33d1dfe977313'),
    (89, '42917379-fce3-483c-a82c-1337f13edd13', '892f7a3b2d7c2e174523d193f9d68cb0'),
    (89, 'a27931ea-64ea-454f-accb-9fa60b949e42', 'edf8179be71ffe1bb86282b03d349f66'),
    (90, '7465eeec-00f5-4b73-9a31-860ac6df293d', '2f91d8e5242c638e793c09721c1d6c40'),
    (91, '33362729-0ede-498f-92f4-601a6c25eb50', 'c111f3cccf63638fa0d11f9173f0f0f2'),
    (92, '9f054983-16f6-450a-b8e8-3bb2c3f5ceba', 'd4888ce419cdf6b56dc7fc8769b37a3c'),
    (93, '320df8b9-ad50-4b3a-ae93-ff6bad0cd3ea', 'e24bd4eab20d1697901bc9107349b9e8'),
    (94, '89c4d2f2-4c4c-4f94-aeaf-eab47245d019', '16a0a538709e0405b8604ab9a6cbe623'),
    (95, '1b727239-e935-42b0-a80e-0b200568ef10', 'fef24b2f8a47b81b9b19df7e3f928c29'),
    (96, '4b7bf5ca-5f68-49e5-ad59-a950c339f31c', '8e0ee405a7a303799db06e78bf1d9496'),
    (97, '4a32d56e-af59-40c5-a854-00f7ea9e7f0b', 'd09a7645144f48ac7aca16150428b8d0'),
    (98, 'eebae7b9-39a7-486f-a97e-76c7d331477a', '4e64f0423189d2c0dc5981d41132b75b'),
    (99, 'd35c4106-e9f5-495d-bead-24b16dae13a8', '1acd2055827b75eb2e0c9f1bf8b35c5d'),
    (100, '89bc1705-376c-4801-9e29-73e2658d8e67', 'fc13aa47cdb2af7fd3c6d6a118cd3cf7'),
    (101, '67b03219-0491-4b21-bf0e-39e020d8b759', '545d8fdbdcbcd6bb68b7f9ce0314091b'),
    (102, '4a1fbfdb-3bb1-4cf3-bfb7-3274451193d1', '76c48e74646cbf609ffdf58f534b3f57'),
    (103, '2eb1f507-f61e-43ec-a102-d2014735c35f', '32e3ace8af9c1e530c55187944c89b7c'),
    (104, '8d17e462-4946-445e-b5e8-8547756dccae', 'd5d7201859aa81fa95db69446ad5461b'),
    (105, '94849aab-a122-4a14-88df-8287bbbab17e', 'd106e1593d8d4c851334bc9d86192e25'),
    (106, '88d76ffc-c2e1-4be0-8e36-9b0e56bcfc2f', '29218b7d8fc5e7b166c5160768a4fdb3'),
    (107, 'aab8180b-2c92-4250-bc8a-4df505178f46', '4c176adc60a329f42dd1abd421d485ec'),
    (108, 'ffa7fcf5-b2ab-46ce-adb3-652a11d58db6', '2d30c0e70b460304d0d73dbcfee1408e'),
    (109, 'fe48bcd3-2393-4173-a940-c13fe1ea831d', 'caeb424f9be422cb3378e638fe84afcb'),
    (110, '6ebf6705-f1b7-4277-8a89-544fb4ef9f69', '90286cea33465157f9495b1cbf181580'),
    (111, 'ca309e3e-293e-4483-9361-2c962735084f', '9647e5a315b1361f7d969d2b4758f3b7'),
    (112, '5966fc41-e8f7-417d-97af-ea1f00e7620b', '2f6cdfe95733b69f9beb2b30d4cabcf6'),
    (113, '5fb59736-6720-4289-9cba-15ac9a8b9c82', 'a783498627288505e682c08a9c537b17'),
    (114, 'f06bf5b3-99f6-49e8-83d1-4ae7a4883b8c', 'e982377a3b0d9a613c0207f5afc611cc'),
    (115, '833384ea-8d11-4bd6-955f-c2a971e79636', '8199e3eaecc6133b1acc8d3568ff0752'),
    (116, '48bdace2-0866-44dc-a666-121cec352479', '3587fd8fb94aa7ec201ecef8cb8f672a'),
    (117, '49dc9809-836c-4dd7-bd66-8e32923bd7c2', '3043dcd4c6ba6d026fcfc5f44d6393e3'),
    (118, '156f5ab1-9019-458d-a14f-609e62f67b5f', 'eec04707ace844608764c31bf6d1e001'),
    (119, 'c05d3b29-2589-4107-b63a-69474422f34e', '86253f4bcb89e37c40426055201cac4f'),
    (120, '1929e1f0-dd51-4414-9b82-d269164e2c47', 'eddcf2017c4feb4a2edb50def519adc1'),
    (120, 'ded490fd-5329-42ec-8e2a-facab131d287', 'c62ee083a9f0e6a21fbb7dbc444740bf'),
    (120, '09e8a1c2-d3a7-4c7f-ad31-5a091666021a', '6eba87bfff51fc70c7134137b5234b10'),
    (120, '427cdc54-7d1b-49d4-8646-9b1e82f0abd7', 'eddcf2017c4feb4a2edb50def519adc1'),
    (120, '8fd5345e-227b-4f39-a23a-bfbd9532d1fa', 'c62ee083a9f0e6a21fbb7dbc444740bf'),
    (120, '8c1cf215-7580-4697-9111-8ed0b4237ee3', '6eba87bfff51fc70c7134137b5234b10'),
    (121, '24d360f8-5e19-41e3-be13-eb471a63b024', 'cb524c2daab1b9caf0b968d1d111b43d'),
    (122, '7602ee2b-2216-4a04-8157-1d7789a098a2', '1d7be8648a5a477f15d2c0b5256960e4'),
    (123, 'a72b9102-628c-4ad0-850e-a20958312a7b', 'dfc372b7a3a5866d1448bb0e84b2d1e0'),
    (124, '1916bdf4-a6c4-48c4-85b3-1c4c34328613', '4b8ffbeaceacba0becedd3d8d6bae85a'),
    (124, '7a0ae4dc-61f2-414d-a582-db8a9ebcaca3', '4b8ffbeaceacba0becedd3d8d6bae85a'),
    (125, '01c9058e-d3fc-4444-8218-f8b8b1450e2e', '547f68cbd9a88f76a9a8f778cce4cc81'),
    (126, '928664ad-547f-405f-ac1b-3323bf6b6d47', 'd5fa2e466f35305ceb2b9cb9e119fb1e'),
    (126, '5412669a-e4c8-4131-ba33-fd79d935bdbe', 'd5fa2e466f35305ceb2b9cb9e119fb1e'),
    (127, 'de50ff89-b927-4ba1-a13a-bba44ab589cf', 'e5cc3ef6eccb1cc14d145d1d5d5b69c1'),
    (128, '142eeb2b-a101-4c76-8739-d0de535e333d', 'd841c62bbc3a70984bff8febd25f2c78'),
    (128, 'dded5393-1e58-41da-a7f7-7124deef0d3c', 'd841c62bbc3a70984bff8febd25f2c78'),
    (129, '46666816-1e37-4dd7-b187-328dbdec9e3c', 'a1cdbad0b4dd827d0279a4cfa05f7a80'),
    (129, '75a0f2b5-9d8e-4001-b80c-3734206ce650', 'a1cdbad0b4dd827d0279a4cfa05f7a80'),
    (130, 'ed238ef0-a167-405d-918a-6ebdcb165705', '68b61aa8c738427dee844ebb87e0819c'),
    (130, '57d3be61-06cf-44d8-9bd5-39c868bd40c4', '68b61aa8c738427dee844ebb87e0819c'),
    (131, '00b91a5d-cadf-4424-9e96-bd09f56b64bc', '46f7c3046f0cf4849323e72781ba219b'),
    (132, '4e493d2a-e13d-4469-90f0-5fc2f32e7cb9', '28eeaa86b1a1e8a32e18c55dc2c57e00'),
    (133, 'ebc2fd2e-b976-4337-810b-c3468f7b2f01', '77dd9d01c461cb767e8ba5ee492ddf92')
), checks (number, place, before_code, typed, after_code) AS (VALUES
    (1, 0, NULL::text, NULL::text, 'get_balance({"deposit": 200, "points": 0})'),
    (2, 0, NULL, NULL, 'Solution().numberOfSteps(14)
Solution().numberOfSteps(8)
Solution().numberOfSteps(123)
Solution().numberOfSteps(0)'),
    (3, 0, NULL, NULL, 'Solution().targetIndices([1, 2, 5, 2, 3], 2)
Solution().targetIndices([1, 2, 5, 2, 3], 5)
Solution().targetIndices([1, 2, 5, 2, 3], 4)
Solution().targetIndices([7], 7)'),
    (4, 0, NULL, NULL, 'p = ParkingSystem(1, 1, 0)
p.addCar(1)
p.addCar(2)
p.addCar(3)
p.addCar(1)'),
    (5, 0, 'with open("notes.txt", "w", encoding="utf-8") as f:
    f.write("Buy milk\nStudy Python today\nCall mom\n")', NULL, NULL),
    (6, 0, NULL, NULL, 'Solution().isAnagram("anagram", "nagaram")
Solution().isAnagram("rat", "car")
Solution().isAnagram("ab", "a")
Solution().isAnagram("aacc", "ccac")'),
    (7, 0, NULL, NULL, NULL),
    (8, 0, NULL, NULL, 'r = Rectangle(3, 4)
r.area()
r.perimeter()
str(r)
str(Rectangle(10, 2))
Rectangle(10, 2).perimeter()'),
    (9, 0, NULL, NULL, 'Solution().smallestEvenMultiple(5)
Solution().smallestEvenMultiple(6)
Solution().smallestEvenMultiple(1)'),
    (10, 0, NULL, NULL, 's = MinStack()
s.push(-2)
s.push(0)
s.push(-3)
s.getMin()
s.pop()
s.top()
s.getMin()
s.push(-2)
s.pop()
s.getMin()'),
    (11, 0, NULL, NULL, 'Solution().average([4000, 3000, 1000, 2000])
Solution().average([1000, 2000, 3000])
Solution().average([48000, 59000, 99000, 13000, 78000])'),
    (12, 0, NULL, NULL, 'Solution().kidsWithCandies([2, 3, 5, 1, 3], 3)
Solution().kidsWithCandies([4, 2, 1, 1, 2], 1)
Solution().kidsWithCandies([12, 1, 12], 10)'),
    (13, 0, 'with open("file.txt", "w", encoding="utf-8") as f:
    f.write("\n".join(f"Line {i}" for i in range(1, 13)))', NULL, NULL),
    (13, 1, 'with open("file.txt", "w", encoding="utf-8") as f:
    f.write("one\ntwo\nthree\n")', NULL, NULL),
    (14, 0, NULL, NULL, 's = RandomizedSet()
s.insert(1)
s.remove(2)
s.insert(2)
s.insert(2)
s.getRandom() in (1, 2)
s.remove(1)
s.insert(2)
s.getRandom()'),
    (15, 0, NULL, NULL, 'sorted(Solution().twoSum([2, 7, 11, 15], 9))
sorted(Solution().twoSum([3, 2, 4], 6))
sorted(Solution().twoSum([3, 3], 6))
sorted(Solution().twoSum([-1, -2, -3, -4], -6))'),
    (16, 0, NULL, NULL, 'Solution().subtractProductAndSum(234)
Solution().subtractProductAndSum(4421)
Solution().subtractProductAndSum(10)'),
    (17, 0, NULL, '75', NULL),
    (17, 1, NULL, '50', NULL),
    (17, 2, NULL, '49', NULL),
    (17, 3, NULL, '0', NULL),
    (17, 4, NULL, '100', NULL),
    (17, 5, NULL, '101', NULL),
    (17, 6, NULL, '-1', NULL),
    (18, 0, NULL, NULL, 'Solution().findGCD([2, 5, 6, 9, 10])
Solution().findGCD([7, 5, 6, 8, 3])
Solution().findGCD([3, 3])'),
    (19, 0, 'score = 10', NULL, 'score'),
    (20, 0, 'with open("words.txt", "w", encoding="utf-8") as f:
    f.write("the day is sunny the the\nthe sunny is is\n")', NULL, NULL),
    (21, 0, NULL, NULL, 'sorted(sorted(g) for g in Solution().groupAnagrams(["eat", "tea", "tan", "ate", "nat", "bat"]))
sorted(sorted(g) for g in Solution().groupAnagrams([""]))
sorted(sorted(g) for g in Solution().groupAnagrams(["a", "b", "a"]))'),
    (22, 0, NULL, NULL, 'Solution().pivotIndex([1, 7, 3, 6, 5, 6])
Solution().pivotIndex([1, 2, 3])
Solution().pivotIndex([2, 1, -1])
Solution().pivotIndex([0, 0])'),
    (23, 0, NULL, NULL, 'Solution().isPalindrome(121)
Solution().isPalindrome(-121)
Solution().isPalindrome(10)
Solution().isPalindrome(0)
Solution().isPalindrome(12321)'),
    (24, 0, NULL, NULL, 'Solution().strongPasswordCheckerII("IloveLe3tcode!")
Solution().strongPasswordCheckerII("Me+You--IsMyDream")
Solution().strongPasswordCheckerII("1aB!")
Solution().strongPasswordCheckerII("abcdefg1!")
Solution().strongPasswordCheckerII("ABCDEFG1!")
Solution().strongPasswordCheckerII("Abcdefgh!")
Solution().strongPasswordCheckerII("Abcdefg12")'),
    (25, 0, NULL, NULL, 'b = BrowserHistory("a.com")
b.visit("b.com")
b.visit("c.com")
b.visit("d.com")
b.back(1)
b.back(1)
b.forward(1)
b.visit("e.com")
b.forward(2)
b.back(2)
b.back(7)'),
    (26, 0, NULL, '3
3
3', NULL),
    (26, 1, NULL, '5
5
8', NULL),
    (26, 2, NULL, '5
8
5', NULL),
    (26, 3, NULL, '3
4
5', NULL),
    (27, 0, NULL, NULL, 'q = MyQueue()
q.push(1)
q.push(2)
q.peek()
q.pop()
q.push(3)
q.empty()
q.pop()
q.pop()
q.empty()'),
    (28, 0, NULL, NULL, 'Solution().canConstruct("a", "b")
Solution().canConstruct("aa", "ab")
Solution().canConstruct("aa", "aab")
Solution().canConstruct("", "x")'),
    (29, 0, NULL, NULL, 'len([line for line in open("todo.txt", encoding="utf-8") if line.strip()])'),
    (30, 0, NULL, NULL, 'round(Circle(1).area(), 1)
round(Circle(2).area(), 1)
Square(3).area()
Shape().area()
isinstance(Circle(1), Shape) and isinstance(Square(1), Shape)'),
    (31, 0, NULL, NULL, 'Solution().sum(12, 5)
Solution().sum(-10, 4)
Solution().sum(0, 0)'),
    (32, 0, NULL, NULL, 'Solution().convertTemperature(36.50)
Solution().convertTemperature(122.11)
Solution().convertTemperature(0)'),
    (33, 0, 'r = 7', NULL, NULL),
    (34, 0, NULL, '7', NULL),
    (34, 1, NULL, '12', NULL),
    (35, 0, NULL, NULL, 'Solution().runningSum([1, 2, 3, 4])
Solution().runningSum([1, 1, 1, 1, 1])
Solution().runningSum([3, -1, 2])'),
    (36, 0, NULL, NULL, 'nums = [3, 2, 2, 3]
k = Solution().removeElement(nums, 3)
k
sorted(nums[:k])
nums = [0, 1, 2, 2, 3, 0, 4, 2]
k = Solution().removeElement(nums, 2)
k
sorted(nums[:k])
Solution().removeElement([], 1)'),
    (37, 0, NULL, NULL, 's = Student("Mona")
s.name
for g in (90, 80, 70):
    s.add_grade(g)
s.grades
s.average()
other = Student("Ali")
other.add_grade(50)
other.average()'),
    (38, 0, NULL, NULL, 'Solution().threeConsecutiveOdds([2, 6, 4, 1])
Solution().threeConsecutiveOdds([1, 2, 34, 3, 4, 5, 7, 23, 12])
Solution().threeConsecutiveOdds([1, 1])
Solution().threeConsecutiveOdds([1, 3, 5])'),
    (39, 0, NULL, NULL, 'Solution().firstUniqChar("leetcode")
Solution().firstUniqChar("loveleetcode")
Solution().firstUniqChar("aabb")
Solution().firstUniqChar("z")'),
    (40, 0, NULL, NULL, 'm = Manager("Sara", 30000, 5)
m.name
m.salary
m.team_size
isinstance(m, Employee)'),
    (41, 0, NULL, NULL, 'Solution().plusOne([1, 2, 3])
Solution().plusOne([4, 3, 2, 9])
Solution().plusOne([9])
Solution().plusOne([9, 9, 9])'),
    (42, 0, 'import random
random.randint = lambda a, b: 42
random.randrange = lambda *a: 42
random.choice = lambda a: 42', '50
30
42', NULL),
    (43, 0, NULL, NULL, 'Solution().countOdds(3, 7)
Solution().countOdds(8, 10)
Solution().countOdds(8, 8)
Solution().countOdds(0, 1000000000)'),
    (44, 0, NULL, NULL, 'Solution().getConcatenation([1, 2, 1])
Solution().getConcatenation([1, 3, 2, 1])
Solution().getConcatenation([5])'),
    (45, 0, NULL, NULL, 'safe_divide(10, 4)
safe_divide(-9, 3)
safe_divide(1, 0)
safe_divide("a", 2)
safe_divide(2, "a")'),
    (46, 0, 'is_admin = True', NULL, 'allowed'),
    (46, 1, 'is_admin = False', NULL, 'allowed'),
    (47, 0, NULL, NULL, 's = MyHashSet()
s.add(1)
s.add(2)
s.contains(1)
s.contains(3)
s.add(2)
s.contains(2)
s.remove(2)
s.contains(2)
s.add(1000000)
s.contains(1000000)'),
    (48, 0, 'total = 7384', NULL, NULL),
    (48, 1, 'total = 59', NULL, NULL),
    (49, 0, NULL, NULL, 'import re
log("hello")
line = open("app.log", encoding="utf-8").read().splitlines()[-1]
line.endswith("] hello")
bool(re.fullmatch(r"\[\d{4}-\d\d-\d\d \d\d:\d\d:\d\d\] hello", line))'),
    (50, 0, NULL, NULL, 'Solution().countPrimes(10)
Solution().countPrimes(0)
Solution().countPrimes(2)
Solution().countPrimes(3)
Solution().countPrimes(20000)'),
    (51, 0, NULL, NULL, 'Solution().addDigits(38)
Solution().addDigits(0)
Solution().addDigits(9)
Solution().addDigits(12345)'),
    (52, 0, NULL, NULL, 'Solution().reverse(123)
Solution().reverse(-123)
Solution().reverse(120)
Solution().reverse(1534236469)
Solution().reverse(0)'),
    (53, 0, NULL, NULL, 'Solution().wordPattern("abba", "dog cat cat dog")
Solution().wordPattern("abba", "dog cat cat fish")
Solution().wordPattern("aaaa", "dog cat cat dog")
Solution().wordPattern("abba", "dog dog dog dog")
Solution().wordPattern("aaa", "aa aa aa aa")'),
    (54, 0, NULL, NULL, 'Solution().myAtoi("42")
Solution().myAtoi("   -042")
Solution().myAtoi("1337c0d3")
Solution().myAtoi("0-1")
Solution().myAtoi("words and 987")
Solution().myAtoi("-91283472332")
Solution().myAtoi("91283472332")
Solution().myAtoi("")
Solution().myAtoi("+-12")'),
    (55, 0, NULL, NULL, 'nums = [1, 1, 2]
k = Solution().removeDuplicates(nums)
k
nums[:k]
nums = [0, 0, 1, 1, 1, 2, 2, 3, 3, 4]
k = Solution().removeDuplicates(nums)
k
nums[:k]
Solution().removeDuplicates([5])'),
    (56, 0, NULL, NULL, 'b = Bank([10, 100, 20, 50, 30])
b.withdraw(3, 10)
b.transfer(5, 1, 20)
b.deposit(5, 20)
b.transfer(3, 4, 15)
b.withdraw(10, 50)
b.transfer(1, 9, 5)
b.deposit(0, 5)
b.withdraw(1, 30)
b.withdraw(1, 1)'),
    (57, 0, 'price = 120
quantity = 3
discount = 0.1', NULL, NULL),
    (58, 0, 'with open("students.csv", "w", encoding="utf-8") as f:
    f.write("name,email,grade\nSara,sara@example.com,90\nOmar,omar@example.com,45\nMona,mona@example.com,50\n")', NULL, NULL),
    (59, 0, NULL, '95', NULL),
    (59, 1, NULL, '90', NULL),
    (59, 2, NULL, '89', NULL),
    (59, 3, NULL, '80', NULL),
    (59, 4, NULL, '70', NULL),
    (59, 5, NULL, '65', NULL),
    (59, 6, NULL, '60', NULL),
    (59, 7, NULL, '59', NULL),
    (60, 0, NULL, NULL, 'Solution().uniqueOccurrences([1, 2, 2, 1, 1, 3])
Solution().uniqueOccurrences([1, 2])
Solution().uniqueOccurrences([-3, 0, 1, -3, 1, 1, 1, -3, 10, 0])'),
    (61, 0, 'nums = [5, 3, 8, 3, 1]', NULL, 'nums'),
    (62, 0, NULL, '20', NULL),
    (62, 1, NULL, 'abc
12.5

20', NULL),
    (63, 0, NULL, NULL, 'lib = Library()
lib.add_book(Book("1984", "Orwell"))
lib.add_book(Book("Dune", "Herbert"))
lib.add_book(Book("Animal Farm", "Orwell"))
len(lib.find_by_author("Orwell"))
len(lib.find_by_author("Herbert"))
len(lib.find_by_author("Nobody"))'),
    (64, 0, 'fruits = ["apple", "banana", "cherry"]', NULL, NULL),
    (65, 0, NULL, NULL, 'Solution().finalValueAfterOperations(["--X", "X++", "X++"])
Solution().finalValueAfterOperations(["++X", "++X", "X++"])
Solution().finalValueAfterOperations(["X++", "++X", "--X", "X--"])'),
    (66, 0, NULL, NULL, 'withdraw(100, 30)
withdraw(100, 100)
withdraw(100, 150)
issubclass(InsufficientFundsError, Exception)'),
    (67, 0, NULL, NULL, 'sorted(Solution().topKFrequent([1, 1, 1, 2, 2, 3], 2))
sorted(Solution().topKFrequent([1], 1))
sorted(Solution().topKFrequent([4, 4, 5, 5, 5, 6], 1))'),
    (68, 0, NULL, NULL, 'Solution().buildArray([0, 2, 1, 5, 3, 4])
Solution().buildArray([5, 0, 1, 2, 3, 4])
Solution().buildArray([0])'),
    (69, 0, NULL, NULL, 'Solution().fizzBuzz(3)
Solution().fizzBuzz(15)
Solution().fizzBuzz(1)'),
    (70, 0, 'with open("students.csv", "w", encoding="utf-8") as f:
    f.write("name,email,grade\nSara,sara@example.com,90\nOmar,omar@example.com,45\nMona,mona@example.com,50\n")', NULL, 'open("passed.csv", encoding="utf-8").read()'),
    (71, 0, NULL, NULL, 'a, b = Student("Sara"), Student("Omar")
py, db = Course("Python"), Course("SQL")
a.enroll(py)
a.enroll(db)
b.enroll(py)
len(py.students)
len(db.students)
len(a.courses)
len(b.courses)'),
    (72, 0, 'year = 2024', NULL, NULL),
    (72, 1, 'year = 2023', NULL, NULL),
    (72, 2, 'year = 1900', NULL, NULL),
    (72, 3, 'year = 2000', NULL, NULL),
    (73, 0, NULL, NULL, 'nums = [0, 1, 0, 3, 12]
ignored = Solution().moveZeroes(nums)
nums
nums = [0]
ignored = Solution().moveZeroes(nums)
nums
nums = [4, 0, 0, 5]
ignored = Solution().moveZeroes(nums)
nums'),
    (74, 0, NULL, '50
1.75', NULL),
    (74, 1, NULL, '70
1.75', NULL),
    (74, 2, NULL, '85
1.75', NULL),
    (74, 3, NULL, '100
1.75', NULL),
    (74, 4, NULL, '100
2', NULL),
    (75, 0, NULL, NULL, 'Solution().frequencySort("bacaba")
Solution().frequencySort("cccaa")
sorted(Solution().frequencySort("Aabb"))
Solution().frequencySort("Aabb")[:2]'),
    (76, 0, NULL, NULL, 'Solution().evalRPN(["2", "1", "+", "3", "*"])
Solution().evalRPN(["4", "13", "5", "/", "+"])
Solution().evalRPN(["10", "6", "9", "3", "+", "-11", "*", "/", "*", "17", "+", "5", "+"])
Solution().evalRPN(["-7", "2", "/"])'),
    (77, 0, NULL, NULL, 'Solution().categorizeBox(1000, 35, 700, 300)
Solution().categorizeBox(200, 50, 800, 50)
Solution().categorizeBox(10000, 1, 1, 5)
Solution().categorizeBox(1000, 1000, 1000, 100)
Solution().categorizeBox(1, 1, 1, 99)'),
    (78, 0, NULL, NULL, 'Solution().findNumbers([12, 345, 2, 6, 7896])
Solution().findNumbers([555, 901, 482, 1771])
Solution().findNumbers([10, 100, 1000, 100000])'),
    (79, 0, NULL, NULL, 'nums1 = [1, 2, 3, 0, 0, 0]
ignored = Solution().merge(nums1, 3, [2, 5, 6], 3)
nums1
nums1 = [1]
ignored = Solution().merge(nums1, 1, [], 0)
nums1
nums1 = [0]
ignored = Solution().merge(nums1, 0, [1], 1)
nums1
nums1 = [4, 5, 6, 0, 0, 0]
ignored = Solution().merge(nums1, 3, [1, 2, 3], 3)
nums1'),
    (80, 0, NULL, NULL, 'c = LRUCache(2)
c.put(1, 1)
c.put(2, 2)
c.get(1)
c.put(3, 3)
c.get(2)
c.put(4, 4)
c.get(1)
c.get(3)
c.get(4)
c.put(3, 30)
c.get(3)'),
    (81, 0, 'with open("students.csv", "w", encoding="utf-8") as f:
    f.write("name,email,grade\nSara,sara@example.com,90\nOmar,omar@example.com,45\nMona,mona@example.com,50\n")', NULL, 'import os
sorted(os.listdir("outbox"))
all(os.path.getsize("outbox/" + name) > 0 for name in os.listdir("outbox"))'),
    (82, 0, NULL, NULL, 'Solution().maximumWealth([[1, 2, 3], [3, 2, 1]])
Solution().maximumWealth([[1, 5], [7, 3], [3, 5]])
Solution().maximumWealth([[2, 8, 7], [7, 1, 3], [1, 9, 5]])'),
    (83, 0, NULL, NULL, 's = ["h", "e", "l", "l", "o"]
ignored = Solution().reverseString(s)
s
s = ["a"]
ignored = Solution().reverseString(s)
s
s = ["H", "a", "n", "a"]
ignored = Solution().reverseString(s)
s'),
    (84, 0, 'first = "Ryan"
last = "Ali"', NULL, NULL),
    (84, 1, 'first = "Mona"
last = "Adel"', NULL, NULL),
    (85, 0, NULL, NULL, 'Solution().numJewelsInStones("aA", "aAAbbbb")
Solution().numJewelsInStones("z", "ZZ")
Solution().numJewelsInStones("abc", "aabbccd")'),
    (86, 0, NULL, NULL, 'Solution().fib(0)
Solution().fib(1)
Solution().fib(2)
Solution().fib(4)
Solution().fib(15)'),
    (87, 0, 'has_ticket = True
is_vip = False
age = 16', NULL, NULL),
    (87, 1, 'has_ticket = True
is_vip = True
age = 16', NULL, NULL),
    (87, 2, 'has_ticket = True
is_vip = False
age = 18', NULL, NULL),
    (87, 3, 'has_ticket = False
is_vip = True
age = 30', NULL, NULL),
    (88, 0, NULL, NULL, 'Solution().shuffle([2, 5, 1, 3, 4, 7], 3)
Solution().shuffle([1, 2, 3, 4, 4, 3, 2, 1], 4)
Solution().shuffle([1, 2], 1)'),
    (89, 0, NULL, NULL, 'Solution().containsDuplicate([1, 2, 3, 1])
Solution().containsDuplicate([1, 2, 3, 4])
Solution().containsDuplicate([1, 1, 1, 3, 3, 4, 3, 2, 4, 2])'),
    (90, 0, 'item = "Laptop"
price = 15000', NULL, NULL),
    (90, 1, 'item = "Phone"
price = 9000', NULL, NULL),
    (91, 0, NULL, '10
y', NULL),
    (91, 1, NULL, '10
n', NULL),
    (91, 2, NULL, '12
y', NULL),
    (91, 3, NULL, '30
n', NULL),
    (91, 4, NULL, '59
y', NULL),
    (91, 5, NULL, '60
y', NULL),
    (91, 6, NULL, '70
n', NULL),
    (92, 0, NULL, NULL, 'Solution().myPow(2.0, 10)
Solution().myPow(2.1, 3)
Solution().myPow(2.0, -2)
Solution().myPow(5.0, 0)
Solution().myPow(1.0, 2147483647)'),
    (93, 0, NULL, NULL, 'Solution().numIdenticalPairs([1, 2, 3, 1, 1, 3])
Solution().numIdenticalPairs([1, 1, 1, 1])
Solution().numIdenticalPairs([1, 2, 3])'),
    (94, 0, NULL, NULL, 'sorted(Solution().permute([1, 2, 3]))
sorted(Solution().permute([0, 1]))
Solution().permute([1])'),
    (95, 0, NULL, NULL, 'nums = [1, 2, 3, 4, 5, 6, 7]
ignored = Solution().rotate(nums, 3)
nums
nums = [-1, -100, 3, 99]
ignored = Solution().rotate(nums, 2)
nums
nums = [1, 2]
ignored = Solution().rotate(nums, 5)
nums
nums = [1, 2, 3]
ignored = Solution().rotate(nums, 0)
nums'),
    (96, 0, NULL, NULL, 'Solution().longestConsecutive([100, 4, 200, 1, 3, 2])
Solution().longestConsecutive([0, 3, 7, 2, 5, 8, 4, 6, 0, 1])
Solution().longestConsecutive([])
Solution().longestConsecutive([1, 0, 1, 2])'),
    (97, 0, NULL, NULL, 'Solution().smallerNumbersThanCurrent([8, 1, 2, 2, 3])
Solution().smallerNumbersThanCurrent([6, 5, 4, 8])
Solution().smallerNumbersThanCurrent([7, 7, 7, 7])'),
    (98, 0, 'age = 10
weekend = True', NULL, 'price'),
    (98, 1, 'age = 10
weekend = False', NULL, 'price'),
    (98, 2, 'age = 12
weekend = True', NULL, 'price'),
    (98, 3, 'age = 30
weekend = False', NULL, 'price'),
    (98, 4, 'age = 60
weekend = True', NULL, 'price'),
    (98, 5, 'age = 70
weekend = False', NULL, 'price'),
    (99, 0, NULL, NULL, 'Solution().defangIPaddr("1.1.1.1")
Solution().defangIPaddr("255.100.50.0")'),
    (100, 0, NULL, NULL, 'Solution().isSameAfterReversals(526)
Solution().isSameAfterReversals(1800)
Solution().isSameAfterReversals(0)'),
    (101, 0, NULL, NULL, 'sorted(Solution().intersection([1, 2, 2, 1], [2, 2]))
sorted(Solution().intersection([4, 9, 5], [9, 4, 9, 8, 4]))
sorted(Solution().intersection([1], [2]))'),
    (102, 0, NULL, 'Mona', NULL),
    (102, 1, NULL, 'Ali Hassan', NULL),
    (103, 0, 's = "programming"', NULL, NULL),
    (104, 0, NULL, NULL, 'Solution().isPalindrome("A man, a plan, a canal: Panama")
Solution().isPalindrome("race a car")
Solution().isPalindrome(" ")
Solution().isPalindrome("0P")'),
    (105, 0, NULL, NULL, '[sorted(x) for x in Solution().findDifference([1, 2, 3], [2, 4, 6])]
[sorted(x) for x in Solution().findDifference([1, 2, 3, 3], [1, 1, 2, 2])]'),
    (106, 0, NULL, '2
3', NULL),
    (106, 1, NULL, '10
-4', NULL),
    (107, 0, NULL, NULL, 'Solution().missingNumber([3, 0, 1])
Solution().missingNumber([0, 1])
Solution().missingNumber([9, 6, 4, 2, 3, 5, 7, 0, 1])
Solution().missingNumber([1])'),
    (108, 0, NULL, ' 2000 
2026  ', NULL),
    (108, 1, NULL, '1990
2026', NULL),
    (109, 0, NULL, NULL, 'Solution().repeatedSubstringPattern("abab")
Solution().repeatedSubstringPattern("aba")
Solution().repeatedSubstringPattern("abcabcabcabc")
Solution().repeatedSubstringPattern("a")'),
    (110, 0, NULL, NULL, 'Solution().isHappy(19)
Solution().isHappy(2)
Solution().isHappy(1)
Solution().isHappy(7)'),
    (111, 0, 'data = [3, 1, 4, 1, 5, 9, 2]', NULL, NULL),
    (112, 0, NULL, NULL, 'Solution().diagonalSum([[1, 2, 3], [4, 5, 6], [7, 8, 9]])
Solution().diagonalSum([[1, 1, 1, 1], [1, 1, 1, 1], [1, 1, 1, 1], [1, 1, 1, 1]])
Solution().diagonalSum([[5]])'),
    (113, 0, NULL, 'apple
banana
quit', NULL),
    (113, 1, NULL, 'quit', NULL),
    (114, 0, NULL, NULL, 'Solution().transpose([[1, 2, 3], [4, 5, 6], [7, 8, 9]])
Solution().transpose([[1, 2, 3], [4, 5, 6]])
Solution().transpose([[1]])'),
    (115, 0, NULL, NULL, 'm = [[1, 2, 3], [4, 5, 6], [7, 8, 9]]
ignored = Solution().rotate(m)
m
m = [[5, 1, 9, 11], [2, 4, 8, 10], [13, 3, 6, 7], [15, 14, 12, 16]]
ignored = Solution().rotate(m)
m'),
    (116, 0, NULL, NULL, 'grid = [[1, 2, 3], [4, 5, 6], [7, 8, 9]]
sorted(get_neighbors(grid, 1, 1))
sorted(get_neighbors(grid, 0, 0))
sorted(get_neighbors(grid, 2, 1))
sorted(get_neighbors([[1]], 0, 0))
sorted(get_neighbors([[1, 2, 3]], 0, 2))'),
    (117, 0, NULL, NULL, 'Solution().islandPerimeter([[0, 1, 0, 0], [1, 1, 1, 0], [0, 1, 0, 0], [1, 1, 0, 0]])
Solution().islandPerimeter([[1]])
Solution().islandPerimeter([[1, 0]])'),
    (118, 0, NULL, NULL, 'board = [[0, 1, 0], [0, 0, 1], [1, 1, 1], [0, 0, 0]]
ignored = Solution().gameOfLife(board)
board
board = [[1, 1], [1, 0]]
ignored = Solution().gameOfLife(board)
board'),
    (119, 0, 'CREATE TABLE World (name TEXT, continent TEXT, area BIGINT, population BIGINT, gdp BIGINT);
INSERT INTO World VALUES (''Afghanistan'', ''Asia'', 652230, 25500100, 20343000000), (''Albania'', ''Europe'', 28748, 2831741, 12960000000),
  (''Algeria'', ''Africa'', 2381741, 37100000, 188681000000), (''Andorra'', ''Europe'', 468, 78115, 3712000000),
  (''Bigland'', ''Asia'', 3000000, 10, 5), (''Fullland'', ''Asia'', 10, 25000000, 5), (''Nearly'', ''Asia'', 2999999, 24999999, 5);', NULL, NULL),
    (120, 0, 'CREATE TABLE products (id INT PRIMARY KEY, name TEXT, category TEXT, price NUMERIC(10,2), stock INT);
INSERT INTO products VALUES
  (1, ''Laptop'', ''Electronics'', 25000, 5), (2, ''Mouse'', ''Electronics'', 350, 80), (3, ''Desk'', ''Furniture'', 4200, 12),
  (4, ''Chair'', ''Furniture'', 2800, 0), (5, ''Notebook'', ''Stationery'', 45.50, 300), (6, ''Pen'', ''Stationery'', 12, 500),
  (7, ''Phone'', ''Electronics'', 14000, 20);', NULL, NULL),
    (121, 0, 'CREATE TABLE Customer (id INT PRIMARY KEY, name TEXT, referee_id INT);
INSERT INTO Customer VALUES (1, ''Will'', NULL), (2, ''Jane'', NULL), (3, ''Alex'', 2), (4, ''Bill'', NULL), (5, ''Zack'', 1), (6, ''Mark'', 2);', NULL, NULL),
    (122, 0, 'CREATE TABLE Patients (patient_id INT PRIMARY KEY, patient_name TEXT, conditions TEXT);
INSERT INTO Patients VALUES (1, ''Daniel'', ''YFEV COUGH''), (2, ''Alice'', ''''), (3, ''Bob'', ''DIAB100 MYOP''), (4, ''George'', ''ACNE DIAB100''), (5, ''Alain'', ''DIAB201''), (6, ''Sara'', ''SADIAB100'');', NULL, NULL),
    (123, 0, 'CREATE TABLE Customers (id INT PRIMARY KEY, name TEXT);
CREATE TABLE Orders (id INT PRIMARY KEY, customerId INT);
INSERT INTO Customers VALUES (1, ''Joe''), (2, ''Henry''), (3, ''Sam''), (4, ''Max'');
INSERT INTO Orders VALUES (1, 3), (2, 1), (3, 1);', NULL, NULL),
    (124, 0, 'CREATE TABLE order_items (order_id INT, product TEXT, unit_price NUMERIC(10,2), quantity INT);
INSERT INTO order_items VALUES (1, ''Pen'', 12, 10), (1, ''Notebook'', 45.50, 2), (2, ''Mouse'', 350, 1), (3, ''Desk'', 4200, 0);', NULL, NULL),
    (125, 0, 'CREATE TABLE Employee (id INT PRIMARY KEY, salary INT);
INSERT INTO Employee VALUES (1, 500), (2, 900), (3, 900), (4, 700);', NULL, NULL),
    (125, 1, 'CREATE TABLE Employee (id INT PRIMARY KEY, salary INT);
INSERT INTO Employee VALUES (1, 500);', NULL, NULL),
    (125, 2, 'CREATE TABLE Employee (id INT PRIMARY KEY, salary INT);
INSERT INTO Employee VALUES (1, 500), (2, 500);', NULL, NULL),
    (126, 0, 'CREATE TABLE Employees (employee_id INT PRIMARY KEY, name TEXT, salary INT);
INSERT INTO Employees VALUES (9, ''Hana'', 7700), (2, ''Meir'', 3000), (3, ''Michael'', 3800), (7, ''Adam'', 7400), (8, ''Kareem'', 6100);', NULL, NULL),
    (127, 0, 'CREATE TABLE Department (id INT PRIMARY KEY, name TEXT);
CREATE TABLE Employee (id INT PRIMARY KEY, name TEXT, salary INT, departmentId INT);
INSERT INTO Department VALUES (1, ''IT''), (2, ''Sales'');
INSERT INTO Employee VALUES (1, ''Joe'', 85000, 1), (2, ''Henry'', 80000, 2), (3, ''Sam'', 60000, 2), (4, ''Max'', 90000, 1), (5, ''Janet'', 69000, 1), (6, ''Randy'', 85000, 1), (7, ''Will'', 70000, 1);', NULL, NULL),
    (128, 0, 'CREATE TABLE Users (user_id INT PRIMARY KEY, name TEXT);
INSERT INTO Users VALUES (2, ''bOB''), (1, ''aLICE''), (3, ''MONA''), (4, ''z'');', NULL, NULL),
    (129, 0, NULL, NULL, 'SELECT count(*) FROM pg_database WHERE datname = ''practice'';'),
    (130, 0, 'CREATE DATABASE practice;', NULL, 'SELECT rolcanlogin, rolsuper, rolcreatedb, has_database_privilege(''student'', ''practice'', ''CONNECT'') AS can_connect
FROM pg_roles WHERE rolname = ''student'';'),
    (131, 0, NULL, NULL, 'INSERT INTO students (name, email) VALUES (''Mona'', ''mona@example.com'');
INSERT INTO students (name, email) VALUES (NULL, ''empty@example.com'');
INSERT INTO students (name, email) VALUES (''Sara'', ''mona@example.com'');
SELECT id, name, email, created_at IS NOT NULL AS has_date FROM students;'),
    (132, 0, 'CREATE TABLE students (id SERIAL PRIMARY KEY, name TEXT);
INSERT INTO students (name) VALUES (''Mona''), (''Ali'');', NULL, 'INSERT INTO courses (title, price) VALUES (''SQL'', 100);
INSERT INTO courses (title, price) VALUES (''Python'', -1);
INSERT INTO enrollments (student_id, course_id) SELECT 1, id FROM courses WHERE title = ''SQL'';
INSERT INTO enrollments (student_id, course_id) SELECT 1, id FROM courses WHERE title = ''SQL'';
SELECT s.name, c.title FROM enrollments e JOIN students s ON s.id = e.student_id JOIN courses c ON c.id = e.course_id;'),
    (133, 0, 'CREATE TABLE students (id SERIAL PRIMARY KEY, name TEXT);
INSERT INTO students (name) VALUES (''Mona''), (''Ali'');
CREATE TABLE courses (id SERIAL PRIMARY KEY, title TEXT, price NUMERIC(10,2));
INSERT INTO courses (title, price) VALUES (''SQL'', 100), (''Python'', 200);', NULL, 'INSERT INTO students (id, name) VALUES (901, ''Hana''), (902, ''Omar'');
INSERT INTO courses (id, title, price) VALUES (901, ''Java'', 50), (902, ''Git'', 0);
INSERT INTO enrollments (student_id, course_id) VALUES (901, 901), (902, 902);
DELETE FROM students WHERE id = 901;
DELETE FROM courses WHERE id = 902;
SELECT student_id, course_id FROM enrollments WHERE student_id > 900;')
)
INSERT INTO assignment_checks (assignment_id, order_index, before_code, typed, after_code)
SELECT DISTINCT ON (a.id, c.place) a.id, c.place, c.before_code, c.typed, c.after_code
FROM assignments a
JOIN questions q ON q.id = a.id OR q.hash = md5(a.title || E'\n' || a.instructions)
JOIN checks c ON c.number = q.number
WHERE a.solution IS NOT NULL
ORDER BY a.id, c.place, q.id = a.id DESC;

-- Answers from before this are checked too.
UPDATE assignment_submissions s SET check_result = 'WAITING', check_asked_at = now()
WHERE EXISTS (SELECT 1 FROM assignment_checks c WHERE c.assignment_id = s.assignment_id);
