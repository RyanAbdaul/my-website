-- Examples for every assignment on the site. This holds nothing else: no accounts, no answers, no test data.
-- A question is found by its id, or by its title and text (hashed) where the id is another one. One that isn't on a server is skipped.
WITH questions (number, id, hash) AS (VALUES
    (1, 'b583d018-8b9e-4c7e-b727-70d9e2aeb3a1'::uuid, '2927512f89e969707bae602de10a72ee'),
    (2, '52d29bb7-c5cf-4891-bd80-fad6172f21bd', '22948d755991c5e7a9b6adf989357058'),
    (3, 'b5c45180-3aa5-4416-92cb-a3cf79a6d6b7', 'd2fb4dcd74c8be42ea46495dae2de565'),
    (4, 'cbb79635-fae4-4b60-b6b4-689377aa450d', '1a8cd8313fce85bd8162c97933bbf559'),
    (5, '404fcee3-dc75-4dea-88c2-4ca2a1d4ef8f', '632b8eca8090bfe123c0dc37c1acfa3a'),
    (6, '95d7038b-f8ee-4c5e-875e-c8f7f728c7ea', '27e14b437a7c88d028f215893fa665c3'),
    (7, '1bc60711-f656-4c01-bf11-8593a717a803', '8f341585f76ceb7bd3bc16b9280171ef'),
    (8, '39ce6938-0e54-4230-85d9-826486fb7d0a', 'a04599801157aac2442293981615b933'),
    (9, 'c2f50522-d811-464e-b613-54e1298705b7', 'b517914afc0a63b8e77b5d402362985a'),
    (10, 'd9073533-4dbf-4f11-ab25-2aab11c3c38f', 'e459dd1b52b5c07130a0e7b9dafa074f'),
    (11, 'a8789a17-c814-4e16-b81b-f526c1c57543', '8051b60ae320c2ecb6951486dcfab213'),
    (12, 'faa8df4f-9aaf-4984-96b8-76fc240f57cf', '32007d2b3d1152d32f0d3c862e3dbfef'),
    (13, 'db16f972-73c0-4e4c-866e-996c79298d80', '6b17ccc0887b295f63f47771f04263f0'),
    (14, '4115e5b8-bd26-4819-a8f4-b8619317f16e', 'aa3be8025868a9c001c89f0fe8c10485'),
    (15, 'fe8eba2b-3a8f-4f2f-b17e-7c61bac1f266', '2eecee2d46ebccb8a33ea5244e5159ee'),
    (16, '5a5453de-5eab-4946-84d0-531d3cfe131b', 'baa1308e28c2ef48097abcfd7a49b314'),
    (17, 'eed304f0-97b6-4799-99e3-c60510046736', 'd3dc86b018d9143df216274a7bfddb5b'),
    (18, '9ee52efc-9a61-42e9-82f7-ac8710f1751b', '0cd40889e8e421b1e15e854a6a38f705'),
    (19, 'bf096675-9017-4f77-8a33-9da4657faafd', 'f5025fcd5200836b2568c46561d3a58d'),
    (20, 'd80138d8-6cfb-44f8-aa66-73d20e26be59', '4af95026e56343a275005c818b3b06f5'),
    (21, '7e96d992-6714-4fb6-bc4c-15c5c50d2ba4', 'e4e0db037ee70ac3f985b86111d66a62'),
    (22, '2e944a6d-7dd5-48fb-b7a8-355e578abcb5', '35b5593116a4c744494771ff4c8c88d4'),
    (23, 'cf65cc2b-51f4-4201-92fd-0d7bd58e4d31', '645d04d5c1c0aa3a3e2e0927a7769416'),
    (24, 'c8074438-e6fa-4ef0-bb37-d8d03f770644', '04c6ef6dac128b52e0c2992f8b4adb36'),
    (25, '7c4d6ecd-f986-4e57-be8f-8470e3f34dec', 'a65b9b31a15300a9ac6bb0e3aa1f4026'),
    (26, '8a7ddfe7-b040-44f9-9cd4-b9bdc393e7ce', '6222e7c1b42a15b764a31c84013ace9d'),
    (27, 'cd6d8b79-e470-4635-bcd1-c5849c834019', 'bda3225421716834f4be8ca166dea269'),
    (28, 'c40d1b71-cdd4-4c72-9d59-d7834dd004bd', 'e4e3c8537cf27c7d6157e0c29c92100c'),
    (29, 'ab41be40-d701-4b8e-aba9-5c45a51008c6', '3a4562b0bbd550f84fd5c1f9b4dfecec'),
    (30, 'ebe77467-65df-4329-b75e-c799519dfa07', 'f6a5129d8623d78e8b7d1c4b6c42ea21'),
    (31, '7465eeec-00f5-4b73-9a31-860ac6df293d', '2f91d8e5242c638e793c09721c1d6c40'),
    (32, 'd35c4106-e9f5-495d-bead-24b16dae13a8', '1acd2055827b75eb2e0c9f1bf8b35c5d'),
    (33, '46d28d0b-6f5b-4ec6-8bd8-7a647eb77d61', 'b1d994c7b9ed5f2e0fbf4e157611f1e1'),
    (34, '6f67ee5c-c713-428c-8651-a56977c02ac5', 'f49becfce1efae2b4dcfc5eca48970b9'),
    (35, '29966e26-ff32-4960-ba67-05a70b60af53', '5e9dc83d818612317c5debf6b35ec210'),
    (36, '8bd475aa-3761-47f7-9a75-996737d09ad1', 'ea7bcd9519c08764648f3f509fd3e702'),
    (37, '13df76c5-30c6-4bea-a12b-62ec8e7f9554', 'f36a89f366dfb0bd170dde5e8074b774'),
    (38, '6d9ce06b-00fc-4990-86b9-01e86e291784', '03c4c414eacb1704643f278c60678a1d'),
    (39, 'c7b1ee69-d940-4203-a327-9f3408a3dd06', 'fbc46a8f1b5337f2ece794be23a3b4a0'),
    (40, 'ea5b2607-6df0-4b48-9847-31876ae6312b', '88fc612df7add3b31418ae513abb3214'),
    (41, 'a525a11e-5a39-4884-9d87-2d15aa9c482d', '77d6fad1757fb0deddff74041c5b39eb'),
    (42, 'c4d6938f-0726-4a58-82c6-8db2cb3a3c8e', '95a65e576d1b835230c58c8317b39b35'),
    (43, '9a27a23a-0b44-4b27-bc42-26d1d6989e6a', '79040e6ab7f088907f79c0fdd74bdf09'),
    (44, '0d0d8ddd-7a40-4638-b50b-2233a8a61c00', 'ae25a32b39f37aca7c2c13cdec6cfe5e'),
    (45, 'fe5f8dce-ff0d-4a60-a657-30e6abb4421d', '77627b505cba6d5b98761f09ba11b118'),
    (46, '8a7a4071-8b1a-4e83-b9f6-2da45a97bddd', '78dd45575748b108d78ab1c096edeabe'),
    (47, 'c86ba650-0960-4950-bce1-591d20c24a8b', '7fec0f613b3ac42559b69690acb1be54'),
    (48, 'f40fe6f5-206e-4ef2-9b98-5324a0b1200b', '5a7b69c86cd26f03c1f1ebbb40cc857d'),
    (49, '89bc1705-376c-4801-9e29-73e2658d8e67', 'fc13aa47cdb2af7fd3c6d6a118cd3cf7'),
    (50, '4a1fbfdb-3bb1-4cf3-bfb7-3274451193d1', '76c48e74646cbf609ffdf58f534b3f57'),
    (51, '88d76ffc-c2e1-4be0-8e36-9b0e56bcfc2f', '29218b7d8fc5e7b166c5160768a4fdb3'),
    (52, 'ffa7fcf5-b2ab-46ce-adb3-652a11d58db6', '2d30c0e70b460304d0d73dbcfee1408e'),
    (53, '1e2c355a-9cb5-422e-ab9c-2c1be0c47e33', '37b80b18169d5332a43f3d216f331f5f'),
    (54, '3071a2ee-868a-4d72-8dc4-1b0115e8ecbb', '81f193c708a598aac2c850435a5bbb31'),
    (55, 'a09f7d78-4a5c-4e78-9bd4-7a54c82d42fc', 'b06166692973a1c0902a5d907603ab0e'),
    (56, '227073dc-eb11-474f-b7b3-35f1cdbaf1f4', 'adba7d1170e1cb4e73543739bbb479bc'),
    (57, '5b20fed0-374c-4828-bae7-1cfa204dff2d', '132b480c4cf861347faf63344951c1b8'),
    (58, '4a25cc69-2f9f-4685-82cc-b0938c42d643', '5d6a54ccaf4aeb7d918fe6e060b9e266'),
    (59, 'e0126805-fbd5-4f6a-b1fe-05a1d94728a6', 'e252d7a83153fa8413e2bd47b2b6aad8'),
    (60, '3bb89506-1534-449e-b47f-f1b3f00cb13d', '3177555e9b45c5bd34109dc8c7de183c'),
    (61, '9dc8d22e-8dda-43d1-a4d0-8812924523e2', '7e8eee13f472d62096c3265376f1d4da'),
    (62, '03457808-df4d-41e8-92f0-87729ae614b2', '050fce2e32a2aed95b1d6031e59cafb9'),
    (63, '618d4704-c74f-43e5-ac21-6aed1e9a0e78', 'c78a7b2c02e28f72a7f1a41e4aaf04bb'),
    (64, '3c21b17e-def1-4cbc-a07e-922c1cd7c75b', 'dc2ffcbeff3d2b35d55a1aad7d6bd808'),
    (65, '91ffccfe-d1a9-4d78-b6de-a6a870740207', 'c67da3983c9842edd32620980883e0e7'),
    (66, '33362729-0ede-498f-92f4-601a6c25eb50', 'c111f3cccf63638fa0d11f9173f0f0f2'),
    (67, 'eebae7b9-39a7-486f-a97e-76c7d331477a', '4e64f0423189d2c0dc5981d41132b75b'),
    (68, 'bf67c398-e3cb-4571-b80a-7b38f68dbe88', 'a19a64732f43f5b0e65509c1dd5eca16'),
    (69, '55f0160d-0f10-42ea-883f-b31495792875', '0eb1a980acf5f5d74b62f864e4710c99'),
    (70, '2cc2ba63-3740-42c0-97cb-d2853dd8ef92', '013b699e099e74f39645366a0d660366'),
    (71, 'ac16ab8b-3adf-4382-89b0-2c465eaa2dc6', '7cc4c4c099b48f46699932a7a79f1c20'),
    (72, '879c0f34-bac1-47d0-abf6-98b29b1d0174', '8a453e15ff9fb6c882ab49e50ddce9dd'),
    (73, 'b20b7f15-a155-49a2-99b5-08c2ce6af662', '901f0e2f9707ba159752fe6f3438a7cf'),
    (74, '898bf833-9077-4644-870f-16958f4892bd', '91a034338283a0cce12e84bc9acb4f39'),
    (75, '2e96aecd-086d-4377-8c6c-e22b8e2019d3', '8e908841c90e01a2607cb234af8bc6c6'),
    (76, '2acdc290-6505-41b1-919a-732bf755e7ce', 'b06650735f296a9c17385ea5454e5ff2'),
    (77, '63c29ad7-802c-4a54-8180-c39b78934796', '1fa014fd2e47f07c208e1dcacdc00194'),
    (78, '320df8b9-ad50-4b3a-ae93-ff6bad0cd3ea', 'e24bd4eab20d1697901bc9107349b9e8'),
    (79, '4a32d56e-af59-40c5-a854-00f7ea9e7f0b', 'd09a7645144f48ac7aca16150428b8d0'),
    (80, '9b865703-7613-4fc6-9f3f-509d9b2dc2a3', '22d764d0cde80778acd423578fa21003'),
    (81, '6490121e-2270-40dd-a4a4-c4ba3932ff96', '4fd2b1c3c14f2af8f49809fd42bf0eed'),
    (82, '7b369112-4d7e-403e-8f1a-c681fd9dda0a', '4b0f7a80c8cb3f62235d81545108150a'),
    (83, '6e9b6252-44e3-44ac-bb51-b1f09a9f7329', '0811c8ce63966a4af6380e1847953b21'),
    (84, '9486997d-a99b-498e-a5b3-755f084a5766', 'f9193731aca1a139b4de02ed23272310'),
    (85, '2409a988-f6e1-4da9-887c-66fb29eb6c44', 'f695918cd1262affbb9d09faa08a9287'),
    (86, 'fe6ac4ff-e418-47f4-b266-e69ed31703f5', '34fc465a7726d2243767065334e1802b'),
    (87, '89e4b237-cfeb-42c9-a0cf-387273854e6b', '8b63481e2681ab55d6a6d8d53f5b667c'),
    (88, '48fddb31-9497-4488-b1a7-eb3124124a94', '7ffd2f5017be735a7b07eec672d012e5'),
    (89, 'c3785fdd-657a-468c-b41f-f82a77ffd6f7', '58f6c756bdb97793ce740fc27af2e6dc'),
    (90, 'cf3580f1-0f76-44bb-965b-f470d8dcfd0c', '9ac1b9e88a31a032835afc2a60fe64d7'),
    (91, '7206b483-548d-4e13-b48c-1386045a4be2', '26a42ab771c603cdf9790921206b817d'),
    (92, '0c40c88f-a351-47dc-811b-455973c929eb', '2c3ca72081f48b29b806b72ad45005e8'),
    (93, '21543d01-cd5b-4744-b00f-dad6ec19aa1e', '938f31089ac5a3cc5ea396b2d619dd08'),
    (94, '78c4045b-95a2-486a-9194-2cc1bb0d78a9', 'ba31c63282f86b8a75f942575e669310'),
    (95, '40a1f94d-adc7-40a4-b820-dccb9d00d268', 'df6fe03c7e6840a4d489cb947e0bf0d1'),
    (96, 'a24dd5ea-78bf-4a39-acfb-ed6a6729874b', 'ef127e27298ac650ec88e64a0e96d458'),
    (97, '8984e85f-3808-400f-a855-b11c4a4eecad', 'a1a5c515a110ba64640ee85e988568b4'),
    (98, 'a27931ea-64ea-454f-accb-9fa60b949e42', 'edf8179be71ffe1bb86282b03d349f66'),
    (99, 'aab8180b-2c92-4250-bc8a-4df505178f46', '4c176adc60a329f42dd1abd421d485ec'),
    (100, '319d1a28-624b-484c-83df-6ad75ab85477', 'a7367b0bb32972cc654958d8046eba52'),
    (101, '899894f5-2858-41d9-9d32-c87ad7c35704', '694d9137896d60c65c5e92b8525e8dec'),
    (102, '2c83e392-18e7-47db-a87a-0d232b158d53', '79f8f151b8cffc3d37960f395c5f592c'),
    (103, '9e8ab944-de62-462a-ac9d-9ec3af16a40c', 'd6f7edd7fa9ac217dc1ac5da01e9c616'),
    (104, 'b9d07153-2160-4559-b577-59fe78605f76', 'fdbe5ef3f07c9e9454245c7352e5010c'),
    (105, 'f980110d-e5ee-47f6-976f-960e6a0aaad0', 'ca58adfd6590b3225ac0c9e45814283a'),
    (106, '0b34bee5-9bd5-4d24-8f2e-e83aa3d00cc5', 'f5d9d03465df6e1036b935da4abc6e2e'),
    (107, 'b613921c-0f30-43b7-b254-83feb220c7d2', '49dc1babdaa02bd795fdba2493635a14'),
    (108, 'd769df3f-27a7-47eb-9089-fdc44b7dbc74', 'b2a2aa256970588d82fc786ad2fd8f6e'),
    (109, '38ce43ae-95f3-4ca6-8f58-08f8abebc561', '28e66c68e978d32a8a1dacfbce57949d'),
    (110, '6eea7abd-aa88-4001-a5ec-05f69d6722b9', '08fd4a6cba2d84b7f5b33d1dfe977313'),
    (111, '1b727239-e935-42b0-a80e-0b200568ef10', 'fef24b2f8a47b81b9b19df7e3f928c29'),
    (112, '2eb1f507-f61e-43ec-a102-d2014735c35f', '32e3ace8af9c1e530c55187944c89b7c'),
    (113, '8d17e462-4946-445e-b5e8-8547756dccae', 'd5d7201859aa81fa95db69446ad5461b'),
    (114, 'fe48bcd3-2393-4173-a940-c13fe1ea831d', 'caeb424f9be422cb3378e638fe84afcb'),
    (115, '5966fc41-e8f7-417d-97af-ea1f00e7620b', '2f6cdfe95733b69f9beb2b30d4cabcf6'),
    (116, 'f06bf5b3-99f6-49e8-83d1-4ae7a4883b8c', 'e982377a3b0d9a613c0207f5afc611cc'),
    (117, '833384ea-8d11-4bd6-955f-c2a971e79636', '8199e3eaecc6133b1acc8d3568ff0752'),
    (118, '48bdace2-0866-44dc-a666-121cec352479', '3587fd8fb94aa7ec201ecef8cb8f672a'),
    (119, '49dc9809-836c-4dd7-bd66-8e32923bd7c2', '3043dcd4c6ba6d026fcfc5f44d6393e3'),
    (120, '156f5ab1-9019-458d-a14f-609e62f67b5f', 'eec04707ace844608764c31bf6d1e001'),
    (121, 'a1b906bc-50f0-490c-bc82-4579e0791623', 'e5b03d588d22a0f55e2512e4369f6b59'),
    (122, 'ea62a2a5-1b05-472f-80b7-ee7139e1075e', 'd677bb08a3240a27c4eefbec4b016d82'),
    (123, '9ccc7099-645c-4c04-9a9b-fb4f68c9ad79', 'dfb8eb0abcb846b04788ea8ae775dadb'),
    (124, '22448eb5-1ac2-4f12-bc47-468bc3b62c27', '63b8613c4f4302841996ac6aaa19a1ff'),
    (125, '42d5c122-c617-4217-afa3-4128a4f96b86', '1e4f69f9cea6b875642b58d04e25b904'),
    (126, 'be391e4c-0a52-4556-a51b-63c2b581a931', '5f6dfe2dcf6beaed2b15e81cb8b5af85'),
    (127, '3c694133-a50c-41d5-9fc2-6e716ac9fe6b', 'a230d875f8fd8729d442d248f374ec96'),
    (128, '699a5038-68e0-4fa7-b1fa-68c431d292af', '8a182018facdf9fa64f56e8d394059bd'),
    (129, 'f9608620-66db-4b34-856b-0eaea0b08dc5', '8df9da12093784966625c9bd402040a6'),
    (130, 'fdd64cea-9aad-49a3-a7d9-3338c701b05d', '6cc6c1bd1107d4cbd02d1d7342f52d56'),
    (131, 'd47dc45a-d002-42ba-bed2-28d3b1c89a25', 'b51487f1d9c3dfefbaf2692dcc9b30b1'),
    (132, 'eda66c6b-4662-4794-9e86-e1b37a0240e0', '30b1d95769c32769c36c66a9c62c140a'),
    (133, '07c6f93e-54ff-42bb-be61-df5280db6947', '875e1ed4ad1cb45fdf942e63f4723f37'),
    (134, 'e03be83c-6cb5-4ff1-87c6-80620968151d', '742c3e1643c7bbe16983f6ea22d7699b'),
    (135, '907dfb7b-c6c6-43ba-8672-84f8d4ccb0bb', 'eff1e01c7287a8e6c054eaec225d25d8'),
    (136, '41ad6f22-3076-45ee-8c7d-679d2492edaa', '8901042d2eb811d5f0d810e1c63ea40c'),
    (137, '42917379-fce3-483c-a82c-1337f13edd13', '892f7a3b2d7c2e174523d193f9d68cb0'),
    (138, '4b7bf5ca-5f68-49e5-ad59-a950c339f31c', '8e0ee405a7a303799db06e78bf1d9496'),
    (139, '67b03219-0491-4b21-bf0e-39e020d8b759', '545d8fdbdcbcd6bb68b7f9ce0314091b'),
    (140, '94849aab-a122-4a14-88df-8287bbbab17e', 'd106e1593d8d4c851334bc9d86192e25'),
    (141, '6ebf6705-f1b7-4277-8a89-544fb4ef9f69', '90286cea33465157f9495b1cbf181580'),
    (142, 'ca309e3e-293e-4483-9361-2c962735084f', '9647e5a315b1361f7d969d2b4758f3b7'),
    (143, '5fb59736-6720-4289-9cba-15ac9a8b9c82', 'a783498627288505e682c08a9c537b17'),
    (144, '0d501cbb-afef-4923-aec2-2c7bb8611331', 'de451d23db1dd5a3f0b6a6839a912bbf'),
    (145, '88628281-2ec1-4e13-a31a-25e49ea461a6', '39ed602eb36b5e698b99257a610bf0a9'),
    (146, '254854fc-aad2-46eb-aee7-caa362691246', 'dae3a96633e967142d27c3596f09219d'),
    (147, 'd46c82ea-db49-43c6-af2f-600abca55edf', 'b49275015307d0575fa2957261047dd5'),
    (148, 'f05a82a7-5cac-4762-83cf-d883960dbee4', 'c027a5ba1d2b2489394e85e0ecefbd51'),
    (149, '4b8b6570-02fd-45d1-a2dc-4f261d881884', '1999bfdfa1cc2cd229dace8c44e57955'),
    (150, '225c31e5-ef17-4a92-bbff-7467258cf83e', 'f8f734f741a9afa925af3179ff815354'),
    (151, '1b390a66-3958-404c-8565-1bca678171e1', 'd5ec94a9f53bd351cf1280a84e387d2f'),
    (152, '19ca93c1-648c-4d22-bee3-375035efcb60', 'be7c86c544d53dfb4cabb05b254b7bdf'),
    (153, '3fd17dee-dd02-41a6-8740-881105371de4', 'a9ee39dde9fded8cbd66a30aa0a3ec85'),
    (154, 'cc60f028-7e4d-4764-b7d7-06f9a6a62b2a', '7e245ef26b4ada1563787e1ac55a29eb'),
    (155, '9f054983-16f6-450a-b8e8-3bb2c3f5ceba', 'd4888ce419cdf6b56dc7fc8769b37a3c'),
    (156, '89c4d2f2-4c4c-4f94-aeaf-eab47245d019', '16a0a538709e0405b8604ab9a6cbe623'),
    (157, 'cd7b974e-a21d-49c5-8357-e459348c9f35', '2d89892ad85b41254f565cfb453c9161'),
    (158, 'a51d553e-150d-497e-b4d8-af092811edf5', '969866f735391c029091de3e81ab9e91'),
    (159, 'd89f0841-64ca-4862-aef3-3545f105068c', 'bc3f8ef982bd0f172dca45d69543949f'),
    (160, '96a3053d-9913-46b8-9269-a6ce8bfccc3f', '05091aaa900f94ee0886e0e2bb28764e'),
    (161, '9cea38e6-60a1-4fc5-863c-659eec268432', '2e949b1e28ce649b0755ac8812b19c3b'),
    (162, '352e8184-46c8-4341-8776-ece0710d201e', '4719aad2a6999ccec52f02a2c358d5be'),
    (163, '4c65cfb3-0282-4da6-95df-ad8dd0386609', '3a9e345657c856e74746b1bbc2b0891e'),
    (164, '8aef427a-63a2-49f0-8e93-9be1fbd89b9b', '64eb4c725caae46d15406b9187be1abc'),
    (165, 'a639fc04-77bf-484a-bf19-bf2079238fd5', '8425f6653cf930faf7425de40d9d762e'),
    (166, '2f561342-ce0f-4d97-a0a8-1e269c7c47c4', 'd7ac418e9076ab46634dabb891a1a3fb'),
    (167, 'c75ce96f-f533-4a46-8c29-34eb2d16e124', '3f5ecb8650394a7108bec45b3701e0a6'),
    (168, 'c1f432e3-1eb2-456b-8b32-6a5f1616db50', '3790efe01300d0f64d89c4ec41577611'),
    (169, 'e5e82340-14c4-4e3e-8a2f-aa0966d6a59f', '2739783d617b538b88d33df8ce407cfd'),
    (170, 'b2c8a76b-2ec0-4912-bbfc-8d1932598ee0', '118c75228394402ed5a26a02eded7431'),
    (171, '43ee0331-793a-4171-b59c-4d3eafc459d6', '206155f29ccc53d1fcf776b27339638c'),
    (172, '62002bdb-b75e-4991-a4e2-f2e8701cee7e', '16fa2adc068359f04064296bdc1e16b3'),
    (173, '2ce86544-b30d-4591-a7cb-348381496bc6', 'dd49886382ea82bd82894f0f04449dda'),
    (174, '18dbd0ca-dcc2-48b6-9d96-ae71c5fe0f40', '187c2137079c1acfb930d33f36db59d8'),
    (175, '0cfc2827-1786-4fc1-99a3-1449e810ab07', '1a38278ecc7816c2c4fe4b0ded85e2e7'),
    (176, 'b54312f9-663b-46f5-9af6-39ad1eb50e7b', 'ba9acdcab9b1454a0c1e496c4dea57d1'),
    (177, '7a680ca9-7134-4a5b-b6cc-aaf7769947d1', 'a194f17f674ffec48c39b023c6d63205'),
    (178, '270ad4d4-5d68-4502-827b-52b29a9bd36a', 'f4aab9196c38a05a397d5002dfa736b3'),
    (179, '852a2273-26a1-4cd2-adb0-66a740c6d011', 'e07fadc9f9bccc420bda92b764f0966a'),
    (180, '80d80eb7-b278-409b-9df9-8a012e38ea64', 'bb83e068afd40877738d215cf25ca0b9'),
    (181, '27a5b47f-bc44-4b22-bb9f-c46ecb04c33a', '04ae5a9262b029ea59ba5c9c7b35e4c3'),
    (182, '46666816-1e37-4dd7-b187-328dbdec9e3c', 'a1cdbad0b4dd827d0279a4cfa05f7a80'),
    (183, 'ed238ef0-a167-405d-918a-6ebdcb165705', '68b61aa8c738427dee844ebb87e0819c'),
    (184, '00b91a5d-cadf-4424-9e96-bd09f56b64bc', '46f7c3046f0cf4849323e72781ba219b'),
    (185, '4e493d2a-e13d-4469-90f0-5fc2f32e7cb9', '28eeaa86b1a1e8a32e18c55dc2c57e00'),
    (186, 'ebc2fd2e-b976-4337-810b-c3468f7b2f01', '77dd9d01c461cb767e8ba5ee492ddf92'),
    (187, '1929e1f0-dd51-4414-9b82-d269164e2c47', 'eddcf2017c4feb4a2edb50def519adc1'),
    (188, 'ded490fd-5329-42ec-8e2a-facab131d287', 'c62ee083a9f0e6a21fbb7dbc444740bf'),
    (189, '09e8a1c2-d3a7-4c7f-ad31-5a091666021a', '6eba87bfff51fc70c7134137b5234b10'),
    (190, '1916bdf4-a6c4-48c4-85b3-1c4c34328613', '4b8ffbeaceacba0becedd3d8d6bae85a'),
    (191, '928664ad-547f-405f-ac1b-3323bf6b6d47', 'd5fa2e466f35305ceb2b9cb9e119fb1e'),
    (192, '142eeb2b-a101-4c76-8739-d0de535e333d', 'd841c62bbc3a70984bff8febd25f2c78'),
    (193, 'c05d3b29-2589-4107-b63a-69474422f34e', '86253f4bcb89e37c40426055201cac4f'),
    (194, '24d360f8-5e19-41e3-be13-eb471a63b024', 'cb524c2daab1b9caf0b968d1d111b43d'),
    (195, '7602ee2b-2216-4a04-8157-1d7789a098a2', '1d7be8648a5a477f15d2c0b5256960e4'),
    (196, 'a72b9102-628c-4ad0-850e-a20958312a7b', 'dfc372b7a3a5866d1448bb0e84b2d1e0'),
    (197, '01c9058e-d3fc-4444-8218-f8b8b1450e2e', '547f68cbd9a88f76a9a8f778cce4cc81'),
    (198, 'de50ff89-b927-4ba1-a13a-bba44ab589cf', 'e5cc3ef6eccb1cc14d145d1d5d5b69c1'),
    (181, '265706cc-3be5-41e5-b3ee-33d430e8d890', '04ae5a9262b029ea59ba5c9c7b35e4c3'),
    (182, '75a0f2b5-9d8e-4001-b80c-3734206ce650', 'a1cdbad0b4dd827d0279a4cfa05f7a80'),
    (183, '57d3be61-06cf-44d8-9bd5-39c868bd40c4', '68b61aa8c738427dee844ebb87e0819c'),
    (187, '427cdc54-7d1b-49d4-8646-9b1e82f0abd7', 'eddcf2017c4feb4a2edb50def519adc1'),
    (188, '8fd5345e-227b-4f39-a23a-bfbd9532d1fa', 'c62ee083a9f0e6a21fbb7dbc444740bf'),
    (189, '8c1cf215-7580-4697-9111-8ed0b4237ee3', '6eba87bfff51fc70c7134137b5234b10'),
    (190, '7a0ae4dc-61f2-414d-a582-db8a9ebcaca3', '4b8ffbeaceacba0becedd3d8d6bae85a'),
    (191, '5412669a-e4c8-4131-ba33-fd79d935bdbe', 'd5fa2e466f35305ceb2b9cb9e119fb1e'),
    (192, 'dded5393-1e58-41da-a7f7-7124deef0d3c', 'd841c62bbc3a70984bff8febd25f2c78')
), examples (number, place, input, output, explanation) AS (VALUES
    (1, 0, 'JavaScript', 'Interactive web pages. YouTube uses it for the buttons and the player on its page.', 'One thing people build, then one product you know. Do the same for Python, three times.'),
    (2, 0, 'JavaScript', 'Interpreted. You open the page and the browser runs the code right away, with no build step of your own.', 'Which kind it is, then what happens when you run it. Do the same for Python, and say what is different in the other kind.'),
    (3, 0, 'A small script that sends you the weather every morning', 'Good fit. It is short to write, and speed doesn''t matter here.', 'Good or bad, and one reason. Do the same for each of the four cases.'),
    (4, 0, 'The same check for Java', 'java --version
openjdk 21.0.2 2024-01-16', 'First the command, then what the terminal printed. Your numbers can be different.'),
    (5, 0, 'python hello.py', 'Hello from Sara', 'Sara''s file prints her name. Yours prints your name.'),
    (6, 0, 'pip list', 'Package    Version
---------- -------
pip        25.3
requests   2.32.5', 'requests is in the list, so it is installed. You will see more packages, and your versions can be different.'),
    (7, 0, 'Where do I find the files of a lesson?', 'Course page, then the lesson, then the Resources tab under the video.', 'The way from one page to the next. Describe yours like this.'),
    (8, 0, NULL, 'I want to build a bot that tells me when a game is on sale.', 'One sentence about something you really want to build.'),
    (9, 0, NULL, 'Name: Mona
City: Alexandria
Hobby: Drawing', 'Three lines, each with your own details.'),
    (10, 0, NULL, '2026-12-04
Loading... Done', 'The first line comes from one print. The second line comes from two.'),
    (11, 0, NULL, '+--------+
| Python |
+--------+', 'The top and bottom lines are as wide as the middle one.'),
    (12, 0, 'num1 = 4, num2 = 9', '13', '4 + 9 = 13'),
    (12, 1, 'num1 = -6, num2 = 2', '-4', 'The numbers can be negative.'),
    (13, 0, 'a = 5
b = 9', '9 5', 'a now holds 9, and b holds 5.'),
    (13, 1, 'a = "tea"
b = "coffee"', 'coffee tea', 'It works with any two values.'),
    (14, 0, 'price = 120
quantity = 3
discount = 0.1', 'Subtotal: 360
Discount: 36.0
Total: 324.0', '3 pieces cost 360. The discount is 10% of that, so 324 is left.'),
    (15, 0, 'seconds = minutes * 60', '# turn the minutes into seconds
seconds = minutes * 60', 'The comment says what the line is for. Do this for each line of the code above.'),
    (16, 0, 'd = 7
h = d * 24', 'days = 7
hours = days * 24', 'The same program, but now the names explain it.'),
    (17, 0, NULL, 'Name: Sara
Age: 20', 'What the program prints after you fix it. Add a comment that says what was wrong.'),
    (18, 0, 'What does len("hi") return?', '2, because len() counts the characters.
https://docs.python.org/3/library/functions.html#len', 'The result, the reason and the link.'),
    (19, 0, 'print(Hello)', 'NameError: name ''Hello'' is not defined
Python looked for a variable called Hello. Text needs quotes: print("Hello")', 'The error, what it means, and how to fix it.'),
    (20, 0, 'Add up 3, 9 and 4', 'sum([3, 9, 4])  # 16
I searched for: python add up a list of numbers', 'The code, its result, and what you searched for.'),
    (21, 0, 'print(type([1, 2]))', '<class ''list''>', 'Write your guess first, then run it to check.'),
    (22, 0, 'print(9 / 2)', '4.5', 'A normal division keeps the part after the point. Explain each of your three results like this.'),
    (23, 0, 'print(0.1 + 0.2 == 0.3)', 'False', 'It really prints False. Say why, then compare the same numbers in a way that prints True.'),
    (24, 0, 'celsius = 25', '[298.15, 77.0]', '25 + 273.15 = 298.15, and 25 × 1.80 + 32 = 77.'),
    (24, 1, 'celsius = 10', '[283.15, 50.0]', NULL),
    (25, 0, 'age = "20"', 'Next year you''ll be 21', 'age stays a text in the first line. The result is 20 + 1, not 201.'),
    (26, 0, 'int("12")', '12', 'The text holds a whole number, so it becomes one.'),
    (26, 1, 'float("abc")', 'ValueError: could not convert string to float: ''abc''', 'There is no number in this text, so write it down as an error.'),
    (27, 0, NULL, 'Hello
World', 'Two lines, but print() is written only once.'),
    (28, 0, NULL, 'She said "Python''s great"', 'Both kinds of quotes show in the result.'),
    (29, 0, NULL, 'C:\new\test.txt
Name	Age
Sara	20', 'The path stays on one line with both backslashes, and the ages stand under each other.'),
    (30, 0, 'first = "Ryan"
last = "Ali"', 'Hello, Ryan Ali!', 'Notice the comma, the spaces and the exclamation mark.'),
    (30, 1, 'first = "Mona"
last = "Adel"', 'Hello, Mona Adel!', NULL),
    (31, 0, 'item = "Laptop"
price = 15000', 'Laptop costs 15000 EGP
Laptop costs 15000 EGP
Laptop costs 15000 EGP', 'The same sentence three times, each written in a different way.'),
    (32, 0, 'address = "10.0.0.7"', '"10[.]0[.]0[.]7"', 'Each of the three dots got brackets around it.'),
    (32, 1, 'address = "192.168.1.20"', '"192[.]168[.]1[.]20"', NULL),
    (33, 0, 'Sara, 22, Giza', 'Name: Sara
Age: 22
City: Giza', 'One line for each detail.'),
    (34, 0, 'birth_year = 2000
current_year = 2026', 'Years: 26
Months: 312
Days: 9490', '26 years, 12 months in each, and about 365 days in each.'),
    (35, 0, 'Burger 85, Pizza 120, Juice 40', 'Burger      85.00
Pizza      120.00
Juice       40.00
Subtotal   245.00
VAT         34.30
Service     24.50
Total      303.80', 'The three items cost 245. VAT is 14% of that, and service is 10% of it.'),
    (36, 0, 'km = 5', '5000.00 m
3.11 miles
16404.20 ft', 'The same distance in three units.'),
    (36, 1, 'km = 1', '1000.00 m
0.62 miles
3280.84 ft', NULL),
    (37, 0, 'total = 7384', '2h 3m 4s', '2 hours are 7200 seconds, 3 minutes are 180, and 4 seconds are left.'),
    (37, 1, 'total = 3725', '1h 2m 5s', NULL),
    (38, 0, '937 EGP, 4 friends, 12% tip', 'Total: 1049.44
Each pays: 263
Extra: 2.56', '1049.44 split by 4 is 262.36, so each one pays 263. Together that is a little more than the total.'),
    (39, 0, 'Membership', '"a" in "cat"  # True', 'The name of the type, then one short example with its result.'),
    (40, 0, 'From 5 to 20', 'score += 5  # 10
score *= 2  # 20', 'Two steps, with the score after each one. Yours goes from 10 to 42.'),
    (41, 0, 'r = 7', 'Area: 153.94
Circumference: 43.98', NULL),
    (41, 1, 'r = 1', 'Area: 3.14
Circumference: 6.28', NULL),
    (42, 0, 'low = 4, high = 11', '4', 'The odd numbers are 5, 7, 9 and 11.'),
    (42, 1, 'low = 6, high = 6', '0', '6 is the only number, and it is even.'),
    (43, 0, 'num = 987', '6', '9 + 8 + 7 = 24, then 2 + 4 = 6.'),
    (43, 1, 'num = 5', '5', 'It already has one digit.'),
    (44, 0, 'print(7 < 7)', 'False', '7 is equal to 7, not smaller.'),
    (44, 1, 'print("cat" == "Cat")', 'False', 'Small and capital letters are different.'),
    (45, 0, 'year = 2024', 'True', NULL),
    (45, 1, 'year = 1900', 'False', 'It is divisible by 100 but not by 400.'),
    (45, 2, 'year = 2000', 'True', 'It is divisible by 400.'),
    (46, 0, 'age = 18', 'True', '18 and 60 count too.'),
    (46, 1, 'age = 61', 'False', NULL),
    (47, 0, 'has_ticket = True
is_vip = False
age = 16', 'False', 'There is a ticket, but the person is neither a VIP nor 18.'),
    (47, 1, 'has_ticket = True
is_vip = True
age = 16', 'True', 'A VIP with a ticket can be any age.'),
    (48, 0, 'name = ""', 'Guest', 'An empty name becomes Guest.'),
    (48, 1, 'name = "Mona"', 'Mona', 'A real name stays as it is.'),
    (49, 0, 'num = 430', 'False', '430 becomes 34, and 34 becomes 43. The 0 is lost.'),
    (49, 1, 'num = 72', 'True', '72 becomes 27, and 27 becomes 72.'),
    (50, 0, 'Sara', 'Welcome, Sara!', 'Sara is what the user typed.'),
    (51, 0, '2
3', '5', '5.0 is fine too, but not 23.'),
    (51, 1, '10
-4', '6', NULL),
    (52, 0, '  2005
2026', 'Next birthday: 22
Years until 60: 39', 'The person is 21 now. The spaces before 2005 change nothing.'),
    (53, 0, 'user_age', 'Valid', NULL),
    (53, 1, '3rd_try', 'Not valid. Use third_try', 'A name can''t start with a digit.'),
    (54, 0, 'x = 8
y = 50
print(x * y)', 'hours = 8
price_per_hour = 50
print(hours * price_per_hour)', 'The same result, and now you can tell what it is about.'),
    (55, 0, 'What does Java use for variables?', 'camelCase, for example totalPrice', 'The style, what it is for, and one example.'),
    (56, 0, 'n = 7', '14', '14 is the first number that both 2 and 7 divide.'),
    (56, 1, 'n = 10', '10', '10 is already even.'),
    (57, 0, '73', 'Pass', NULL),
    (57, 1, '40', 'Fail', NULL),
    (57, 2, '120', 'Invalid', 'A score is never above 100.'),
    (58, 0, '3
4
5', 'Scalene', 'All three sides are different.'),
    (58, 1, '6
6
6', 'Equilateral', 'All three sides are equal.'),
    (58, 2, '1
2
9', 'Not a triangle', '9 is longer than 1 + 2.'),
    (59, 0, '3.5', 'It runs', NULL),
    (59, 1, '{}', 'It doesn''t run', 'An empty dictionary counts as false.'),
    (60, 0, 'is_admin = True', 'allowed is True', NULL),
    (60, 1, 'is_admin = False', 'allowed is False', 'Your shorter version must give the same results.'),
    (61, 0, 'user = "Sara"
user_age = 25
has_card = True', 'Payment OK', NULL),
    (61, 1, 'user = "Sara"
user_age = 15
has_card = True', 'Too young', 'It stops at the first problem. You can choose the words.'),
    (62, 0, '85', 'B', NULL),
    (62, 1, '90', 'A', '90 itself is already an A.'),
    (62, 2, '59', 'F', NULL),
    (63, 0, '70
1.75', 'Normal', 'The BMI is about 22.9.'),
    (63, 1, '95
1.70', 'Obese', 'The BMI is about 32.9.'),
    (64, 0, 'length = 12000, width = 5, height = 3, mass = 150', '"Both"', 'One side is longer than 10,000, and the mass is above 100.'),
    (64, 1, 'length = 2000, width = 1000, height = 600, mass = 20', '"Bulky"', 'No side is that long, but the volume is 1,200,000,000.'),
    (64, 2, 'length = 10, width = 20, height = 30, mass = 40', '"Neither"', NULL),
    (65, 0, 'admin
1234', 'Welcome', 'In these examples the right username is admin and the password is 1234.'),
    (65, 1, 'admin
0000', 'Wrong password', NULL),
    (65, 2, 'sara
1234', 'Wrong username', NULL),
    (66, 0, '10
y', '70', 'Under 12, on a weekend.'),
    (66, 1, '30
n', '100', NULL),
    (66, 2, '65
y', '60', 'From 60 on, the day makes no difference.'),
    (67, 0, '8
n', '50', 'Under 12, not on a weekend.'),
    (67, 1, '40
y', '130', 'The prices are the same as in the Medium task.'),
    (68, 0, 'num = 10', '5', '10 → 5 → 4 → 2 → 1 → 0 is five steps.'),
    (68, 1, 'num = 0', '0', 'It is already 0.'),
    (69, 0, 'n = 352', '20', '3 × 5 × 2 = 30 and 3 + 5 + 2 = 10, so 30 - 10 = 20.'),
    (69, 1, 'n = 41', '-1', '4 × 1 = 4 and 4 + 1 = 5, so 4 - 5 = -1.'),
    (70, 0, 'x = 1331', 'True', NULL),
    (70, 1, 'x = -7', 'False', 'Backwards it reads 7-.'),
    (70, 2, 'x = 230', 'False', 'Backwards it reads 032.'),
    (71, 0, 'Start from 30, then the numbers 1 to 10', '35
1
2
4
5
7
8
10', '35 is the first multiple of 7 from 30. Then 3, 6 and 9 are left out. Yours starts from 50 and goes up to 20.'),
    (72, 0, 'arr = [4, 3, 9, 1, 6]', 'True', '3, 9 and 1 are next to each other.'),
    (72, 1, 'arr = [1, 3, 2, 5, 7]', 'False', 'There are four odd numbers, but never three in a row.'),
    (73, 0, 'x = -450', '-54', 'The minus stays in front, and the 0 disappears.'),
    (73, 1, 'x = 1999999999', '0', 'Reversed it is 9999999991, which is too big for 32 bits.'),
    (74, 0, 'operations = ["X++", "++X", "--X"]', '1', '0 + 1 + 1 - 1 = 1'),
    (74, 1, 'operations = ["X--", "--X"]', '-2', NULL),
    (75, 0, 'n = 6', '["1", "2", "Fizz", "4", "Buzz", "Fizz"]', '3 and 6 become Fizz, and 5 becomes Buzz.'),
    (75, 1, 'n = 15', '["1", "2", "Fizz", "4", "Buzz", "Fizz", "7", "8", "Fizz", "Buzz", "11", "Fizz", "13", "14", "FizzBuzz"]', '15 is divisible by both 3 and 5.'),
    (76, 0, 'nums = [7, 48, 1250, 333]', '2', '48 has 2 digits and 1250 has 4.'),
    (76, 1, 'nums = [100, 9]', '0', NULL),
    (77, 0, 'accounts = [[2, 6], [5, 5], [1, 3]]', '10', 'The customers have 8, 10 and 4.'),
    (77, 1, 'accounts = [[4, 1, 1], [2, 2, 2], [0, 7, 0]]', '7', NULL),
    (78, 0, 'nums = [4, 2, 4, 4]', '3', 'The 4s are at 0, 2 and 3. The pairs are (0, 2), (0, 3) and (2, 3).'),
    (78, 1, 'nums = [5, 6, 7]', '0', NULL),
    (79, 0, 'nums = [6, 1, 3, 3]', '[3, 0, 1, 1]', 'Three numbers are smaller than 6, none is smaller than 1, and only 1 is smaller than 3.'),
    (79, 1, 'nums = [9, 9]', '[0, 0]', 'An equal number is not smaller.'),
    (80, 0, 'A tip calculator', '1. Ask for the bill.
2. Ask for the tip percent.
3. Work out the tip.
4. Print the bill with the tip.', 'Short steps in plain words, in order, and no code yet.'),
    (81, 0, 'A traffic light', 'Variables: color
Loop: keep going until someone switches it off
Conditions: after green comes yellow, after yellow comes red, after red comes green', 'The same three parts for your ATM.'),
    (82, 0, '7', '7 x  1 =   7
7 x  2 =  14
7 x  3 =  21
7 x  4 =  28
7 x  5 =  35
7 x  6 =  42
7 x  7 =  49
7 x  8 =  56
7 x  9 =  63
7 x 10 =  70
7 x 11 =  77
7 x 12 =  84', 'Twelve lines, with the numbers under each other.'),
    (83, 0, '50
75
62', 'Higher
Lower
Correct in 3 tries!', 'The secret number here is 62. Higher means that the secret is higher than the guess.'),
    (84, 0, '2
500
3
9999
1
4', 'Invalid amount
1500.0', 'Deposit 500, try to withdraw 9999, show the balance, exit. The big withdrawal is refused, so the money is still there.'),
    (85, 0, 'client = {"deposit": 200, "points": 40}', 'Home: 220.0
Profile: 220.0
Payment: 220.0', '200 plus 40 points at half a pound each.'),
    (85, 1, 'The same client, after the manager''s change', 'Home: 200
Profile: 200
Payment: 200', 'One line changed, and all three pages show the new balance.'),
    (86, 0, 'salary = [3000, 9000, 5000, 4000]', '4500.0', 'Without 3000 and 9000, the average of 5000 and 4000 is 4500.'),
    (86, 1, 'salary = [1000, 2000, 3000]', '2000.0', NULL),
    (87, 0, 'password = "Blue-Sky9"', 'True', NULL),
    (87, 1, 'password = "Sunny-Day7"', 'False', 'The two n''s are next to each other.'),
    (87, 2, 'password = "Blue9-a"', 'False', 'It has only 7 characters.'),
    (88, 0, 'nums = [4, 1, 5]', '[4, 5, 10]', '4, then 4 + 1, then 4 + 1 + 5.'),
    (88, 1, 'nums = [2, -2, 7]', '[2, 0, 7]', NULL),
    (89, 0, 'nums = [8, 3]', '[8, 3, 8, 3]', NULL),
    (89, 1, 'nums = [5]', '[5, 5]', NULL),
    (90, 0, 'n = 12', '5', 'The primes below 12 are 2, 3, 5, 7 and 11.'),
    (90, 1, 'n = 2', '0', '2 is a prime, but it is not less than 2.'),
    (91, 0, 'fruits = ["mango", "kiwi"]', '1. mango
2. kiwi', 'The numbers start at 1, not 0.'),
    (92, 0, 'nums = [2, 0, 1]', '[1, 2, 0]', 'nums[0] is 2, so the first value is nums[2], which is 1.'),
    (92, 1, 'nums = [1, 0, 3, 2]', '[0, 1, 2, 3]', NULL),
    (93, 0, 'nums = [5, 1, 8, 4], target = 12', '[2, 3]', '8 + 4 = 12, and they are at 2 and 3.'),
    (93, 1, 'nums = [6, 3, 6], target = 12', '[0, 2]', 'The same number twice is fine, but not the same place twice.'),
    (94, 0, 'a = 5
b = a
b = 9
print(a)', '5', 'b got a new value, and a kept the old one. Explain your own snippet like this.'),
    (95, 0, 'b.append(4)', '[1, 2, 3] [1, 2, 3, 4]
False', 'a stays the same, and the two ids are not equal.'),
    (96, 0, 'def rename(user): user["name"] = "Mona"
u = {"name": "Sara"}
rename(u)
print(u)', '{''name'': ''Mona''}', 'The function got the same dictionary, not a copy, so the change shows outside too. Explain both of your functions like this.'),
    (97, 0, 'Printing only the first half of a list', 'O(n)', 'Twice as many items means twice as much work.'),
    (98, 0, 'nums = [3, 8, 5, 3]', 'True', '3 is there twice.'),
    (98, 1, 'nums = [1, 9, 4]', 'False', NULL),
    (99, 0, 'nums = [2, 0, 3]', '1', 'There are 3 numbers, so 0, 1, 2 and 3 are possible. Only 1 is missing.'),
    (99, 1, 'nums = [0, 1]', '2', 'The missing number can also be the last one.'),
    (100, 0, 'nums = [4, 1, 4, 2], target = 4', '[2, 3]', 'Sorted it is [1, 2, 4, 4], and 4 is at 2 and 3.'),
    (100, 1, 'nums = [5, 3], target = 9', '[]', '9 is not in the list.'),
    (101, 0, 'candies = [3, 6, 2], extraCandies = 3', '[True, True, False]', 'With 3 more they have 6, 9 or 5. The most anyone has now is 6.'),
    (101, 1, 'candies = [1, 1], extraCandies = 1', '[True, True]', NULL),
    (102, 0, 'nums = [2, 4, 3, 6]', '2', '2 + 4 = 6 on the left, and 6 on the right.'),
    (102, 1, 'nums = [1, 2, 3]', '-1', 'No place has the same sum on both sides.'),
    (103, 0, 'nums = [5, 2, 5, 7], val = 5', '2', 'Two numbers remain, and nums now starts with 2, 7.'),
    (103, 1, 'nums = [1, 1], val = 1', '0', NULL),
    (104, 0, 'digits = [2, 4, 9]', '[2, 5, 0]', '249 + 1 = 250'),
    (104, 1, 'digits = [9, 9]', '[1, 0, 0]', '99 + 1 = 100, which has one digit more.'),
    (105, 0, 'nums = [1, 1, 4, 4, 7]', '3', 'nums now starts with 1, 4, 7.'),
    (105, 1, 'nums = [2]', '1', NULL),
    (106, 0, 'nums = [4, 9, 4]', '2
1
[4, 4, 9]', 'The first three steps on a shorter list: count the 4s, find where 9 is, then sort.'),
    (107, 0, 'nums = [0, 7, 0, 3]', '[7, 3, 0, 0]', '7 still comes before 3.'),
    (107, 1, 'nums = [0]', '[0]', NULL),
    (108, 0, 'nums1 = [2, 6, 0, 0], m = 2, nums2 = [1, 9], n = 2', '[1, 2, 6, 9]', 'The two zeros are only free places for the numbers of nums2.'),
    (108, 1, 'nums1 = [4], m = 1, nums2 = [], n = 0', '[4]', NULL),
    (109, 0, 's = ["c", "o", "d", "e"]', '["e", "d", "o", "c"]', NULL),
    (109, 1, 's = ["h", "i", "!"]', '["!", "i", "h"]', NULL),
    (110, 0, 'nums = [1, 2, 3, 7, 8, 9], n = 3', '[1, 7, 2, 8, 3, 9]', 'One from the first half, then one from the second half.'),
    (110, 1, 'nums = [4, 5], n = 1', '[4, 5]', NULL),
    (111, 0, 'nums = [10, 20, 30, 40], k = 1', '[40, 10, 20, 30]', 'Everyone moves one place to the right, and the last one comes to the front.'),
    (111, 1, 'nums = [1, 2, 3], k = 4', '[3, 1, 2]', 'With three numbers, 4 steps end up like 1 step.'),
    (112, 0, 's = "keyboard"', 'key
oard
kyor
draobyek', 'The same four lines for another word.'),
    (113, 0, 's = "No lemon, no melon"', 'True', 'Without spaces, commas and capitals it is nolemonnomelon.'),
    (113, 1, 's = "Hello!"', 'False', NULL),
    (114, 0, 's = "gogogo"', 'True', 'It is "go" three times.'),
    (114, 1, 's = "hello"', 'False', NULL),
    (115, 0, 'mat = [[1, 0, 2], [0, 3, 0], [4, 0, 5]]', '15', '1 + 3 + 5 and 2 + 4. The 3 in the centre counts only once.'),
    (115, 1, 'mat = [[1, 2], [3, 4]]', '10', NULL),
    (116, 0, 'matrix = [[7, 8], [9, 10], [11, 12]]', '[[7, 9, 11], [8, 10, 12]]', 'The first column became the first row.'),
    (116, 1, 'matrix = [[1, 2, 3]]', '[[1], [2], [3]]', NULL),
    (117, 0, 'matrix = [[1, 2], [3, 4]]', '[[3, 1], [4, 2]]', 'The left column, read from the bottom, is the new top row.'),
    (117, 1, 'matrix = [[2, 4, 6], [1, 3, 5], [7, 8, 9]]', '[[7, 1, 2], [8, 3, 4], [9, 5, 6]]', NULL),
    (118, 0, 'grid = [[1, 2, 3], [4, 5, 6], [7, 8, 9]]
get_neighbors(grid, 1, 1)', '[2, 8, 4, 6]', 'The cells above, below, left and right of 5. Any order is fine.'),
    (118, 1, 'grid = [[1, 2, 3], [4, 5, 6], [7, 8, 9]]
get_neighbors(grid, 0, 0)', '[4, 2]', 'A corner has only two neighbors.'),
    (119, 0, 'grid = [[1, 1]]', '6', 'Two cells side by side: 2 on top, 2 below, and 1 at each end.'),
    (119, 1, 'grid = [[0, 1], [1, 1]]', '8', NULL),
    (120, 0, 'board = [[0, 1, 0], [0, 1, 0], [0, 1, 0]]', '[[0, 0, 0], [1, 1, 1], [0, 0, 0]]', 'The standing line becomes a lying one.'),
    (120, 1, 'board = [[1, 0], [0, 0]]', '[[0, 0], [0, 0]]', 'A cell that is alone dies.'),
    (121, 0, 'parking = ParkingSystem(1, 0, 2)
parking.addCar(1)
parking.addCar(1)
parking.addCar(3)', 'True
False
True', '1 is a big car and 3 is a small one. There is one big place, so the second big car has to leave.'),
    (122, 0, 'stack = MinStack()
stack.push(4)
stack.push(9)
stack.getMin()
stack.top()
stack.push(1)
stack.getMin()
stack.pop()
stack.getMin()', '4
9
1
4', 'After 1 is taken away, 4 is the smallest again.'),
    (123, 0, 'queue = MyQueue()
queue.push(5)
queue.push(8)
queue.peek()
queue.pop()
queue.empty()
queue.pop()
queue.empty()', '5
5
False
8
True', '5 came in first, so it leaves first. peek only looks at it.'),
    (124, 0, 'omar = Student("Omar")
omar.add_grade(60)
omar.add_grade(80)
omar.add_grade(100)
omar.average()', '80.0', '(60 + 80 + 100) / 3 = 80'),
    (125, 0, 'numbers = MyHashSet()
numbers.add(3)
numbers.add(8)
numbers.contains(3)
numbers.remove(3)
numbers.contains(3)
numbers.contains(5)', 'True
False
False', '3 was removed, and 5 was never added.'),
    (126, 0, 'bank = Bank([100, 50])
bank.withdraw(1, 30)
bank.transfer(2, 1, 80)
bank.deposit(5, 10)
bank.transfer(1, 2, 70)', 'True
False
False
True', 'Account 2 has only 50, so it can''t send 80. There is no account 5.'),
    (127, 0, 's = "listen", t = "silent"', 'True', 'The same letters in another order.'),
    (127, 1, 's = "apple", t = "plea"', 'False', 'One p is missing.'),
    (128, 0, 'nums = [9, 2, 6, 1], target = 7', '[2, 3]', '6 + 1 = 7'),
    (128, 1, 'nums = [4, 4], target = 8', '[0, 1]', NULL),
    (129, 0, 'strs = ["tea", "dog", "eat", "god"]', '[["tea", "eat"], ["dog", "god"]]', 'tea and eat have the same letters, and so do dog and god. Any order is fine.'),
    (129, 1, 'strs = ["sun"]', '[["sun"]]', NULL),
    (130, 0, 'ransomNote = "hat", magazine = "that"', 'True', NULL),
    (130, 1, 'ransomNote = "book", magazine = "bok"', 'False', 'The note needs two o''s, and the magazine has one.'),
    (131, 0, 's = "aabcb"', '3', 'c is the only letter that appears once, and it is at 3.'),
    (131, 1, 's = "zz"', '-1', NULL),
    (132, 0, 'pattern = "xyx", s = "red blue red"', 'True', 'x is always red, and y is always blue.'),
    (132, 1, 'pattern = "xy", s = "red red"', 'False', 'Two different letters can''t be the same word.'),
    (133, 0, 'arr = [4, 4, 4, 7, 7, 1]', 'True', '4 is there three times, 7 twice and 1 once.'),
    (133, 1, 'arr = [5, 8]', 'False', 'Both are there once.'),
    (134, 0, 'nums = [6, 6, 6, 2, 2, 9], k = 2', '[6, 2]', '6 is there three times and 2 twice.'),
    (134, 1, 'nums = [7], k = 1', '[7]', NULL),
    (135, 0, 's = "banana"', '"aaannb"', 'Three a, two n, one b.'),
    (135, 1, 's = "keep"', '"eekp"', '"eepk" is right too, because k and p both appear once.'),
    (136, 0, 'jewels = "aB", stones = "aabBB"', '4', 'Two a and two B. The small b is not a jewel.'),
    (136, 1, 'jewels = "k", stones = "KKm"', '0', NULL),
    (137, 0, 'nums = [12, 7, 12]', 'True', '12 is there twice.'),
    (137, 1, 'nums = [5, 10, 15]', 'False', NULL),
    (138, 0, 'nums = [8, 3, 20, 4, 5]', '3', 'The longest run is 3, 4, 5.'),
    (138, 1, 'nums = [10, 30]', '1', 'A number alone is a run of 1.'),
    (139, 0, 'nums1 = [3, 5, 5, 8], nums2 = [5, 9, 8, 8]', '[5, 8]', 'Each value only once, in any order.'),
    (139, 1, 'nums1 = [1], nums2 = [2]', '[]', NULL),
    (140, 0, 'nums1 = [1, 4, 6], nums2 = [4, 7]', '[[1, 6], [7]]', '4 is in both lists, so it is left out.'),
    (140, 1, 'nums1 = [2, 2], nums2 = [2]', '[[], []]', NULL),
    (141, 0, 'n = 7', 'True', '7 → 49 → 97 → 130 → 10 → 1'),
    (141, 1, 'n = 4', 'False', 'It goes round in a circle and never reaches 1.'),
    (142, 0, 'data = [3, 1, 4, 1, 5, 9, 2]', 'Too long: 7 items', 'The result is the same as before.'),
    (143, 0, 'sun
moon
quit', '[''sun'', ''moon'']', 'quit only ends the program, so it is not in the list.'),
    (144, 0, 'print((a := 5) + (b := a * 2))', 'a = 5
b = a * 2
print(a + b)', 'Two variables are made inside one print, which is easy to miss. On separate lines it is clear.'),
    (145, 0, NULL, '12.0
paper
2026-12-27', 'Your second and third lines will be different.'),
    (146, 0, 'nums = [8, 20, 14]', '4', 'The smallest is 8 and the largest is 20. 4 is the biggest number that divides both.'),
    (146, 1, 'nums = [9, 4]', '1', NULL),
    (147, 0, 'total([100, 50])', '171.0', '14% VAT makes them 114 and 57. Python may print 170.99999999999997, and that is fine.'),
    (148, 0, 'print(score)', 'NameError', 'score was never made. Only the name of the error is needed.'),
    (149, 0, 'safe_divide(9, 2)', '4.5', NULL),
    (149, 1, 'safe_divide(5, 0)', 'None', NULL),
    (149, 2, 'safe_divide("8", 2)', 'TypeError: a and b must be numbers', '"8" is a text. You can choose the words of the message.'),
    (150, 0, 's = "   -87 kg"', '-87', 'The spaces and the text after the number are left out.'),
    (150, 1, 's = "abc 5"', '0', 'It doesn''t start with a number.'),
    (150, 2, 's = "99999999999"', '2147483647', 'Too big for 32 bits, so it becomes the biggest number that fits.'),
    (151, 0, 'ten
21', 'Please enter a whole number.
21', 'ten is not a number, so it asks again.'),
    (152, 0, 'withdraw(100, 150)', 'Error: Need 150, have 100
Transaction finished', NULL),
    (152, 1, 'withdraw(100, 30)', 'New balance: 70
Transaction finished', 'The last line shows both times.'),
    (153, 0, 'tokens = ["5", "1", "+", "3", "*"]', '18', '(5 + 1) * 3 = 18'),
    (153, 1, 'tokens = ["7", "-2", "/"]', '-3', '7 / -2 is -3.5, and the part after the point is dropped.'),
    (154, 0, 'n = 6', '8', '0, 1, 1, 2, 3, 5, 8. Counting starts at 0.'),
    (154, 1, 'n = 1', '1', NULL),
    (155, 0, 'x = 3.0, n = 4', '81.0', '3 × 3 × 3 × 3 = 81'),
    (155, 1, 'x = 2.0, n = -1', '0.5', 'A negative power is 1 divided by the positive one.'),
    (156, 0, 'nums = [4, 7]', '[[4, 7], [7, 4]]', NULL),
    (156, 1, 'nums = [2, 5, 9]', '[[2, 5, 9], [2, 9, 5], [5, 2, 9], [5, 9, 2], [9, 2, 5], [9, 5, 2]]', 'Three numbers have six orders. You can list them in any order.'),
    (157, 0, 'r = Rectangle(5, 2)
print(r)
print(r.area())
print(r.perimeter())', 'Rectangle(5x2)
10
14', '5 × 2 = 10, and 5 + 2 + 5 + 2 = 14.'),
    (158, 0, 'numbers = RandomizedSet()
numbers.insert(4)
numbers.insert(4)
numbers.insert(9)
numbers.remove(4)
numbers.getRandom()', 'True
False
True
True
9', '4 was already there the second time. At the end only 9 is left, so it is the only possible answer.'),
    (159, 0, 'history = BrowserHistory("home.com")
history.visit("a.com")
history.visit("b.com")
history.back(1)
history.visit("c.com")
history.forward(1)
history.back(5)', 'a.com
c.com
home.com', 'After visiting c.com there is nothing to go forward to. Going back stops at the first page.'),
    (160, 0, 'Circle(2), Square(4)', 'Circle 12.57
Square 16', 'One line for each shape. The circle is rounded here.'),
    (161, 0, 'Employee("Sara", 15000).describe()', 'Sara earns 15000', NULL),
    (161, 1, 'Manager("Omar", 20000, 3).describe()', 'Omar earns 20000 and manages 3 people', 'The employee''s sentence, with the team added.'),
    (162, 0, 'Library / Book', 'has-a. A library has books, but a library is not a book.', 'The kind, then one sentence that shows it.'),
    (163, 0, 'library = Library()
library.add_book(Book("Emma", "Austen"))
library.add_book(Book("Dracula", "Stoker"))
library.add_book(Book("Persuasion", "Austen"))
print(library.find_by_author("Austen"))', '[''Emma'', ''Persuasion'']', 'Two of the three books are by Austen.'),
    (164, 0, 'mona.enroll(art)
mona.enroll(music)
ali.enroll(art)', 'Art [''Mona'', ''Ali'']
Music [''Mona'']', 'Nobody was added to a course by hand. enroll did it on both sides.'),
    (165, 0, 'cache = LRUCache(2)
cache.put(5, 50)
cache.put(8, 80)
cache.get(5)
cache.put(9, 90)
cache.get(8)
cache.get(5)', '50
-1
50', 'There is room for two. 5 was used after 8, so 8 had to go when 9 came.'),
    (166, 0, 'Hello world
I am learning Python', 'Lines: 2
Words: 6
Chars: 32', 'Spaces and the line break count as characters too.'),
    (167, 0, 'line 1
line 2
line 3
line 4
line 5
line 6
line 7
line 8
line 9
line 10
line 11', 'line 10', 'With fewer than 10 lines, nothing is printed.'),
    (168, 0, 'sun moon sun
star sun moon', 'sun 3
moon 2
star 1', 'The words of all lines are counted together.'),
    (169, 0, NULL, 'Feed the cat
Read 10 pages
Wash the car
Cook dinner', 'The first three lines are still there after the fourth is added.'),
    (170, 0, 'log("Door opened")
log("Light on")
log("Door closed")', '[2026-12-27 10:15:02] Door opened
[2026-12-27 10:15:09] Light on
[2026-12-27 10:16:40] Door closed', 'Every call adds one line, and the older lines stay.'),
    (171, 0, 'First run, add Mona with 80', '{''Mona'': 80}', 'There is no file yet, and that is not an error.'),
    (171, 1, 'Second run, add Ali with 95', '{''Mona'': 80, ''Ali'': 95}', 'Mona came back from the file.'),
    (172, 0, 'name,email,grade
Mona,mona@example.com,88
Ali,ali@example.com,45', 'Mona 88
Ali 45', NULL),
    (173, 0, 'name,email,grade
Mona,mona@example.com,88
Ali,ali@example.com,45
Hana,hana@example.com,50', 'name,email,grade
Mona,mona@example.com,88
Hana,hana@example.com,50', 'What passed.csv holds. 50 is enough to pass.'),
    (174, 0, 'Mona,mona@example.com,88', 'Subject: Your result

Hi Mona,

You scored 88. Congratulations, you passed!', 'This goes into outbox/Mona.txt. You can choose the words.'),
    (174, 1, 'Ali,ali@example.com,45', 'Subject: Your result

Hi Ali,

You scored 45. Don''t give up, let''s look at it together.', 'Another message, because Ali did not pass.'),
    (175, 0, 'Searching for a video on YouTube', 'Frontend: the search box and the list of results.
Backend: finds the videos that match and sends them back.', 'What you see, then what happens behind it. Do this for the app you picked.'),
    (176, 0, 'What happens when you like a photo?', '1. The browser sends: this user likes this photo.
2. The server checks that you are signed in.
3. The database saves the like.
4. The new number of likes comes back to you.', 'One short sentence for each of the four questions. Yours is about Login.'),
    (177, 0, 'Show one note in a notes app', 'GET /notes/7
Database: read
Status: 200, or 404 if there is no such note', 'These three lines for each operation of the Todo app.'),
    (178, 0, 'Why an online calendar, not a paper one?', 'The whole team sees a change at once, so nobody comes to a cancelled meeting.', 'One reason, and the problem it saves you from. Write three like this about databases.'),
    (179, 0, 'book_title, author_name, author_country', 'Problem: the author''s country is written again for every book.
authors(id, name, country)
books(id, title, author_id)', 'What is wrong, then the new tables. Your table needs more than two.'),
    (180, 0, 'A cinema with films, and shows of a film at a certain time', 'films(id, title), primary key: id
shows(id, film_id, starts_at), primary key: id
Foreign key: shows.film_id points to films.id', 'The tables, then the keys, then what they point to.'),
    (181, 0, NULL, 'PostgreSQL 17.2 on x86_64-pc-linux-gnu, 64-bit', 'Your version and your system can be different.'),
    (182, 0, NULL, 'current_database
----------------
practice', 'The answer to step 3, once you are connected to the new database.'),
    (183, 0, '\conninfo', 'You are connected to database "practice" as user "student"', 'It looks something like this when steps 1 and 2 worked. Then try step 3 and write down what it says.'),
    (184, 0, 'INSERT INTO students (name, email)
VALUES (''Sara'', ''sara@example.com'');
SELECT * FROM students;', 'id | name | email            | created_at
---+------+------------------+--------------------
1  | Sara | sara@example.com | 2026-12-27 10:15:02', 'id and created_at were filled in by themselves.'),
    (184, 1, 'INSERT INTO students (email)
VALUES (''ali@example.com'');', 'ERROR: null value in column "name" violates not-null constraint', 'A student without a name is refused.'),
    (185, 0, 'INSERT INTO courses (title, price)
VALUES (''SQL'', -5);', 'ERROR: new row for relation "courses" violates check constraint', 'The price is below zero.'),
    (185, 1, 'Student 1 enrolls in course 1, then again in course 1', 'The first time it works.
The second time: ERROR: duplicate key value violates unique constraint', NULL),
    (186, 0, 'DELETE FROM courses WHERE id = 1;', 'DELETE 1', 'The enrollments of course 1 are gone too.'),
    (186, 1, 'DELETE FROM students WHERE id = 1;', 'ERROR: update or delete on table "students" violates foreign key constraint', 'Student 1 still has an enrollment, so nothing is deleted.'),
    (187, 0, 'products
id | name     | category | price | stock
---+----------+----------+-------+------
1  | Mouse    | Office   | 250   | 40
2  | Lamp     | Home     | 400   | 12
3  | Chair    | Home     | 1800  | 5
4  | Notebook | Office   | 60    | 200', 'name     | price
---------+------
Mouse    | 250
Lamp     | 400
Chair    | 1800
Notebook | 60', 'The answer to question 2. Question 1 shows the whole table.'),
    (188, 0, 'products
id | name     | category | price | stock
---+----------+----------+-------+------
1  | Mouse    | Office   | 250   | 40
2  | Lamp     | Home     | 400   | 12
3  | Chair    | Home     | 1800  | 5
4  | Notebook | Office   | 60    | 200
5  | Desk     | Office   | 3200  | 3
6  | Rug      | Home     | 950   | 8', 'product | price_egp
--------+----------
Desk    | 3200
Chair   | 1800
Rug     | 950
Lamp    | 400
Mouse   | 250', 'There are six products, so the cheapest one is left out.'),
    (189, 0, 'products
id | name     | category | price | stock
---+----------+----------+-------+------
1  | Mouse    | Office   | 250   | 40
2  | Lamp     | Home     | 400   | 12
3  | Chair    | Home     | 1800  | 5
4  | Notebook | Office   | 60    | 200', 'category
--------
Home
Office', 'Question 1: each category once, in any order.'),
    (189, 1, 'products
id | name     | category | price | stock
---+----------+----------+-------+------
1  | Mouse    | Office   | 250   | 40
2  | Lamp     | Home     | 400   | 12
3  | Chair    | Home     | 1800  | 5
4  | Notebook | Office   | 60    | 200', 'name     | category | price
---------+----------+------
Lamp     | Home     | 400
Chair    | Home     | 1800
Notebook | Office   | 60
Mouse    | Office   | 250', 'Question 2: Home comes before Office, and the cheaper product comes first in each.'),
    (190, 0, 'order_items
order_id | product | unit_price | quantity
---------+---------+------------+---------
1        | Pen     | 15         | 4
1        | Bag     | 600        | 1
2        | Pen     | 15         | 10', 'product | quantity | total
--------+----------+------
Pen     | 4        | 60
Bag     | 1        | 600
Pen     | 10       | 150', '15 × 4 = 60'),
    (191, 0, 'Employees
employee_id | name | salary
------------+------+-------
1           | Omar | 9000
2           | Sara | 7000
3           | Mona | 8000
5           | Ali  | 6500', 'employee_id | bonus
------------+------
1           | 9000
2           | 0
3           | 0
5           | 6500', '2 is even, and Mona starts with M, so both get 0.'),
    (192, 0, 'Users
user_id | name
--------+-----
2       | sARA
1       | OMAR
3       | hana', 'user_id | name
--------+-----
1       | Omar
2       | Sara
3       | Hana', 'Sorted by user_id too.'),
    (193, 0, 'World
name      | continent | area    | population
----------+-----------+---------+-----------
Egypt     | Africa    | 1002450 | 110000000
Malta     | Europe    | 316     | 520000
Australia | Oceania   | 7692024 | 26000000', 'name      | population | area
----------+------------+--------
Egypt     | 110000000  | 1002450
Australia | 26000000   | 7692024', 'Egypt is big because of its people, and Australia because of both.'),
    (194, 0, 'Customer
id | name | referee_id
---+------+-----------
1  | Hana | NULL
2  | Omar | 1
3  | Sara | 2
4  | Ali  | NULL', 'name
----
Hana
Omar
Ali', 'Only Sara came through customer 2. Hana and Ali came by themselves, so they count.'),
    (195, 0, 'Patients
patient_id | patient_name | conditions
-----------+--------------+-------------
1          | Omar         | FEVER COUGH
2          | Sara         | DIAB100 FLU
3          | Hana         | ACNE DIAB103
4          | Ali          | XDIAB100', 'patient_id | patient_name | conditions
-----------+--------------+-------------
2          | Sara         | DIAB100 FLU
3          | Hana         | ACNE DIAB103', 'Ali''s code has DIAB1 in the middle, not at the start.'),
    (196, 0, 'Customers
id | name
---+-----
1  | Omar
2  | Sara
3  | Hana

Orders
id | customerId
---+-----------
1  | 2
2  | 2', 'Customers
---------
Omar
Hana', 'Only Sara ordered something.'),
    (197, 0, 'Employee
id | salary
---+-------
1  | 500
2  | 900
3  | 900
4  | 700', 'SecondHighestSalary
-------------------
700', '900 is there twice but counts once, so 700 is the second.'),
    (197, 1, 'Employee
id | salary
---+-------
1  | 500', 'SecondHighestSalary
-------------------
NULL', 'There is no second salary.'),
    (198, 0, 'Employee
id | name | salary | departmentId
---+------+--------+-------------
1  | Omar | 900    | 1
2  | Sara | 800    | 1
3  | Hana | 800    | 1
4  | Ali  | 700    | 1
5  | Mona | 600    | 1
6  | Adam | 500    | 2

Department
id | name
---+------
1  | IT
2  | Sales', 'Department | Employee | Salary
-----------+----------+-------
IT         | Omar     | 900
IT         | Sara     | 800
IT         | Hana     | 800
IT         | Ali      | 700
Sales      | Adam     | 500', 'The top three salaries in IT are 900, 800 and 700, so Mona is out. The rows can be in any order.')
)
INSERT INTO assignment_examples (assignment_id, order_index, input, output, explanation)
SELECT DISTINCT ON (a.id, e.place) a.id, e.place, e.input, e.output, e.explanation
FROM assignments a
JOIN questions q ON q.id = a.id OR q.hash = md5(a.title || E'\n' || a.instructions)
JOIN examples e ON e.number = q.number
ORDER BY a.id, e.place, q.id = a.id DESC;
